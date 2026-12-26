package com.statify.app;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.security.GeneralSecurityException;
import java.util.function.Consumer;

/** Local, user-initiated transfer. No deep link, clipboard, disk, URL or telemetry. */
final class KeyTransfer {
    private KeyTransfer(){}
    static Bitmap render(String qr,int size)throws Exception{
        LinkEnvelope.challengeOf(qr);
        BitMatrix m=new QRCodeWriter().encode(qr,BarcodeFormat.QR_CODE,size,size);
        Bitmap output=Bitmap.createBitmap(m.getWidth(),m.getHeight(),Bitmap.Config.RGB_565);
        int[] row=new int[m.getWidth()];
        for(int y=0;y<m.getHeight();y++){
            for(int x=0;x<m.getWidth();x++)row[x]=m.get(x,y)?Color.BLACK:Color.WHITE;
            output.setPixels(row,0,row.length,0,y,row.length,1);
        }
        return output;
    }
    static void show(MainActivity host,String recoveryKey){
        if(host.isFinishing()||host.isDestroyed()||!host.live.client.active())return;
        LinearLayout box=host.column();
        box.setPadding(host.dp(22),host.dp(18),host.dp(22),host.dp(14));
        box.addView(host.type("Recovery key",23,host.INK,true));
        TextView copy=host.type("Keep this screen private. Anyone with this key and your encrypted backup can read your writing.",16,host.INK,false);
        copy.setPadding(0,host.dp(12),0,host.dp(12));
        box.addView(copy);
        TextView key=host.type(recoveryKey,16,host.INK,false);
        key.setTypeface(android.graphics.Typeface.MONOSPACE);
        key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        key.setSaveEnabled(false);
        key.setTextIsSelectable(false);
        key.setPadding(0,host.dp(15),0,0);
        box.addView(key);
        ScrollView scroll=new ScrollView(host);
        scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(android.os.Build.VERSION.SDK_INT>=30)
            scroll.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        scroll.setSaveFromParentEnabled(false);
        scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(host,host.dark?android.R.style.Theme_Material_Dialog_Alert:
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setView(scroll).setPositiveButton("Done",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LifecycleEventObserver observer=(owner,event)->{
            if(event==Lifecycle.Event.ON_PAUSE || event==Lifecycle.Event.ON_DESTROY)dialog.dismiss();
        };
        Runnable close=dialog::dismiss;
        dialog.setOnDismissListener(d->{
            host.getLifecycle().removeObserver(observer);
            scroll.removeCallbacks(close);
            key.setText("");
        });
        host.getLifecycle().addObserver(observer);
        dialog.show();
        scroll.postDelayed(close,90000);
    }
    static void scan(MainActivity host,Consumer<String> accept){
        final String uid=host.live.client.uid();
        if(host.isFinishing()||host.isDestroyed()||uid==null||uid.isEmpty())return;
        final String unavailable="Can’t scan right now. Check Google Play services and try again.";
        try{
            GmsBarcodeScannerOptions options=new GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build();
            GmsBarcodeScanning.getClient(host,options).startScan().addOnCompleteListener(task->{
                if(host.isFinishing()||host.isDestroyed()||host.live.ending||
                        !uid.equals(host.live.client.uid())||task.isCanceled())return;
                if(!task.isSuccessful()){host.toast(unavailable);return;}
                String qr=task.getResult().getRawValue();
                try{LinkEnvelope.challengeOf(qr);}
                catch(GeneralSecurityException invalid){
                    host.toast("Show a fresh Statify code on the new phone and scan it here.");return;
                }
                accept.accept(qr);
            });
        }catch(RuntimeException e){host.toast(unavailable);}
    }
}
