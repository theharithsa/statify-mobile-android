package com.statify.app;

import android.content.Context;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

/** Public GeoNames cities500 and admin1, CC BY 4.0. The fix never leaves this lookup. */
final class NearbyCity {
    private static final double EARTH_KM = 6371.009;
    private static final int REVIEW_KM = 30, LIMIT_KM = 150;
    private static final double LATITUDE_LIMIT = Math.toDegrees(LIMIT_KM / EARTH_KM);

    static final class Match {
        final City city, alternative, nearbyHub;
        final boolean clear;

        Match(City city, City alternative, City nearbyHub, boolean clear) {
            this.city = city;
            this.alternative = alternative;
            this.nearbyHub = nearbyHub;
            this.clear = clear;
        }

        Match requireReview() { return clear ? new Match(city,alternative,nearbyHub,false) : this; }
    }

    private static String label(DataInputStream in) throws IOException {
        byte[] utf8 = new byte[in.readUnsignedByte()];
        in.readFully(utf8);
        return new String(utf8, StandardCharsets.UTF_8);
    }

    // One small table for region/time zone pairs and one packed array of centres.
    // Resolve only the winning names. No per-place allocation or main-thread I/O.
    static boolean valid(double latitude, double longitude) {
        return Double.isFinite(latitude) && Double.isFinite(longitude)
                && Math.abs(latitude)<=90 && Math.abs(longitude)<=180;
    }

    static Match find(Context app, double latitude, double longitude, float accuracy) throws IOException {
        if (!valid(latitude,longitude) || !Float.isFinite(accuracy) || accuracy<=0) return null;
        return read(app.getResources().openRawResource(R.raw.city_centres),latitude,longitude,accuracy);
    }

    static Match read(InputStream raw, double latitude, double longitude, float accuracy) throws IOException {
        try (InputStream source=raw;
             DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(
                     new GZIPInputStream(source,32768),32768))) {
            String[][] areas = new String[in.readUnsignedShort()][];
            byte[] records = new byte[in.readInt()];
            for (int i=0; i<areas.length; i++) areas[i] = new String[]{label(in),label(in),label(in)};
            in.readFully(records);
            return nearest(areas,records,latitude,longitude,accuracy);
        }
    }

    private static City city(ByteBuffer rows, String[][] areas, int index) {
        rows.position(index);
        int id = rows.getInt();
        String[] region = areas[rows.getShort() & 0xffff];
        int count = rows.get() & 255;
        String name = new String(rows.array(),rows.position(),count,StandardCharsets.UTF_8);
        return new City("geo-"+id,name,region[0],region[1],region[2]);
    }

    static double km(double latitude, double longitude, double lat, double lon) {
        double north = Math.sin(Math.toRadians(lat-latitude)*.5);
        double east = Math.sin(Math.toRadians(lon-longitude)*.5);
        double a = north*north + east*east*Math.cos(Math.toRadians(latitude))*Math.cos(Math.toRadians(lat));
        return 2*EARTH_KM*Math.asin(Math.sqrt(Math.min(1,a)));
    }

    private static Match nearest(String[][] areas, byte[] records, double latitude, double longitude, float accuracy) {
        ByteBuffer rows = ByteBuffer.wrap(records);
        int first=-1, second=-1, population=-1;
        double best=Double.MAX_VALUE, next=Double.MAX_VALUE;
        while (rows.hasRemaining()) {
            double lat=rows.getFloat(), lon=rows.getFloat();
            int people=rows.getInt(), index=rows.position();
            rows.position(index+7+(rows.get(index+6)&255));
            if (Math.abs(latitude-lat)>LATITUDE_LIMIT) continue;
            double distance=km(latitude,longitude,lat,lon);
            if (distance>LIMIT_KM) continue;
            if (distance<best || (distance==best && people>population)) {
                second=first; next=best;
                first=index; best=distance; population=people;
            } else if (distance<next) {
                second=index; next=distance;
            }
        }
        if (first<0) return null;
        City nearest=city(rows,areas,first);
        // A coarse fix may straddle the boundary between two towns. Do not move
        // an existing edition clock when the possible distance ranges overlap.
        boolean clear=best<=REVIEW_KM && accuracy<=5000 && next-best>2*accuracy/1000.0;
        City alternative=!clear && second>=0 ? city(rows,areas,second) : null;
        City hub=nearbyHub(rows,areas,first,population,latitude,longitude);
        return new Match(nearest,alternative,hub,clear);
    }

    // Many directory centres are small suburbs. Offer a recognisable city too,
    // without crossing a regional or clock boundary or changing the first result.
    private static City nearbyHub(ByteBuffer rows, String[][] areas, int first, int population,
                                  double latitude, double longitude) {
        // A district can itself have over 250k residents. In that case offer
        // only a much larger city, never an unrelated peer or another suburb.
        long minimum=population<250000 ? 250000 : 4L*population;
        short area=rows.getShort(first+4);
        int winner=-1;
        double best=25;
        rows.rewind();
        while (rows.hasRemaining()) {
            double lat=rows.getFloat(), lon=rows.getFloat();
            int people=rows.getInt(), index=rows.position();
            rows.position(index+7+(rows.get(index+6)&255));
            if (people<minimum || rows.getShort(index+4)!=area || Math.abs(latitude-lat)>LATITUDE_LIMIT) continue;
            double distance=km(latitude,longitude,lat,lon);
            if (distance<=best) { best=distance; winner=index; }
        }
        return winner<0 ? null : city(rows,areas,winner);
    }
}
