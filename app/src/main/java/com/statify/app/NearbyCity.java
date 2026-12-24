package com.statify.app;

import android.content.Context;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/** Public GeoNames city centroids, CC BY 4.0. No phone fix is persisted. */
final class NearbyCity {
    static String[] find(Context app, double latitude, double longitude) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(app.getResources().openRawResource(R.raw.city_centres),32768)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(7000000);
            byte[] chunk = new byte[32768];
            for (int n; (n = in.read(chunk)) != -1;) out.write(chunk, 0, n);
            return nearest(out.toByteArray(), latitude, longitude);
        }
    }
    static String[] nearest(byte[] data, double latitude, double longitude) {
        ByteBuffer rows = ByteBuffer.wrap(data);
        double cos = Math.cos(Math.toRadians(latitude)), best = Double.MAX_VALUE;
        String[] result = {"", ""};
        while (rows.hasRemaining()) {
            double dy = Math.abs(rows.getFloat() - latitude);
            double dx = Math.abs(rows.getFloat() - longitude);
            int population = rows.getInt(), length = rows.get() & 255, offset = rows.position();
            rows.position(offset+2+length);
            if (dy > .27) continue;
            dx = Math.min(dx,360-dx) * cos;
            double km = 111.2 * Math.hypot(dy,dx);
            if (km > 30) continue;
            // Favour city-level places over tiny adjacent neighbourhoods within the same coarse fix.
            double scale = Math.max(1,Math.min(4,Math.log10(Math.max(1,population))-3));
            double score = (km+2)/scale;
            if (score >= best) continue;
            best=score;
            result[0]=new String(data,offset+2,length,StandardCharsets.UTF_8);
            result[1]=new String(data,offset,2,StandardCharsets.US_ASCII);
        }
        return result;
    }
}
