package com.statify.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** One account-scoped thumbnail in memory. No disk cache, cookies, auth headers or redirects. */
final class ProfilePhoto {
    private static final int MAX_BYTES = 512 * 1024;
    private static final long RETRY_MS = 60_000;
    private String reader;
    private HttpUrl url;
    private Call inFlight;
    private Task<Bitmap> thumbnail;
    private long retryAt;

    private static final class Network {
        static final OkHttpClient CLIENT = new OkHttpClient.Builder()
                .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
                .callTimeout(6,TimeUnit.SECONDS).build();
    }

    // A Firebase profile URL is user-editable. Accept only Google photo hosts.
    static HttpUrl trusted(String address) {
        if (address == null || address.length() > 2048) return null;
        HttpUrl url = HttpUrl.parse(address);
        if (url == null || !url.isHttps() || url.port() != 443 || !url.username().isEmpty()
                || !url.password().isEmpty() || url.fragment() != null || url.encodedPath().equals("/")
                || !url.host().matches("lh[0-9]{1,2}[.](googleusercontent|ggpht)[.]com")) return null;
        return url.newBuilder().query(null).build();
    }

    synchronized Task<Bitmap> get(String account, HttpUrl source) {
        if (source == null || account.isEmpty()) {
            clear();
            return Tasks.forResult(null);
        }
        if (account.equals(reader) && source.equals(url) && SystemClock.elapsedRealtime() < retryAt)
            return thumbnail;
        clear();
        reader = account;
        url = source;
        retryAt = Long.MAX_VALUE;
        TaskCompletionSource<Bitmap> loaded = new TaskCompletionSource<>();
        thumbnail = loaded.getTask();
        Call request = inFlight = Network.CLIENT.newCall(new Request.Builder().url(source).build());
        new Thread(() -> {
            Bitmap image = null;
            try (Response result = request.execute()) {
                ResponseBody body = result.body();
                if (result.isSuccessful() && body != null && body.contentType() != null
                        && "image".equals(body.contentType().type()) && body.contentLength() <= MAX_BYTES
                        && !body.source().request(MAX_BYTES + 1L)) {
                    image = decode(body.bytes());
                }
            } catch (IOException | RuntimeException ignored) {
                // A monogram is sufficient offline. Never log the account or the URL.
            }
            synchronized (ProfilePhoto.this) {
                if (request != inFlight) image = null;
                else {
                    inFlight = null;
                    if (image == null) retryAt = SystemClock.elapsedRealtime() + RETRY_MS;
                }
            }
            loaded.setResult(image);
        },"Statify avatar").start();
        return thumbnail;
    }

    static Bitmap decode(byte[] data) {
        if (data.length == 0 || data.length > MAX_BYTES) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data,0,data.length,options);
        int edge = Math.max(options.outHeight,options.outWidth);
        if (edge > 2048 || Math.min(options.outHeight,options.outWidth) <= 0) return null;
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (edge / options.inSampleSize > 384) options.inSampleSize *= 2;
        return BitmapFactory.decodeByteArray(data,0,data.length,options);
    }

    synchronized void clear() {
        if (inFlight != null) inFlight.cancel();
        inFlight = null;
        reader = null;
        url = null;
        thumbnail = null;
    }
}
