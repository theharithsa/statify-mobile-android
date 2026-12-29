package com.statify.app;

import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.io.*;

/** Trusted local assets only. A calendar can select a composition but cannot supply files. */
class ReaderPack {
        final String name,scene,alt,source;
        final int[][] palette=new int[2][4];
        final JSONObject[] items=new JSONObject[3];
        Bitmap painting;
        final JSONObject compound;
        final Typeface display,body;
        ReaderPack(Context a,JSONObject row)throws Exception{
            name=row.getString("name");scene=row.getString("scene");
            compound=row.optJSONObject("compound");
            String axes;
            switch(scene){
                case "folio":axes="'wdth' 112, 'wght' 570";break;
                case "lattice":axes="'wdth' 78, 'wght' 760";break;
                case "interference":axes="'wdth' 119, 'wght' 420";break;
                case "ink":axes="'wdth' 100, 'wght' 460";break;
                case "canopy":axes="'wdth' 103, 'wght' 530";break;
                default:axes="'wdth' 97, 'wght' 770";
            }
            display=new Typeface.Builder(a.getAssets(),"reader/flex.ttf").setFontVariationSettings(axes).build();
            body=new Typeface.Builder(a.getAssets(),"reader/flex.ttf").setFontVariationSettings("'wght' 425").build();
            source=row.getString("source");alt=row.getString("alt");
            for(int j=0;j<2;j++)for(int i=0;i<4;i++)
                palette[j][i]=Color.parseColor("#"+row.getJSONArray(j==0?"light":"dark").getString(i));
            if(row.has("items"))for(int i=0;i<3;i++)items[i]=row.getJSONArray("items").getJSONObject(i);
            if(row.has("art")||row.has("plate"))try(InputStream in=a.getAssets().open(row.has("plate")?"reader/flight.jpg":"reader/field.jpg")){
                painting=BitmapFactory.decodeStream(in);
                if(painting==null)throw new IOException();
            }
        }
    }
