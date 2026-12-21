package com.ithmn.voleypizarra;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado de la pizarra en coordenadas de campo (metros):
 * campo x 0..18, y 0..9, red en x=9; banquillo x 18.7..21.3.
 */
public class BoardState {
    public static class Drawing {
        public boolean arrow; // true: flecha recta; false: trazo libre
        public int color;
        public float width; // en metros aprox.
        public List<float[]> pts = new ArrayList<>();
    }

    public static class Icon {
        public int type; // 0 saque, 1 recepción, 2 colocación, 3 golpeo, 4 bloqueo
        public float x, y;
        public Icon(int type, float x, float y) { this.type = type; this.x = x; this.y = y; }
    }

    public final float[][] players = new float[12][2]; // 0-5 equipo A, 6-11 equipo B
    public final float[] ball = new float[2];
    public final List<Drawing> drawings = new ArrayList<>();
    public final List<Icon> icons = new ArrayList<>();

    public BoardState() {
        resetPositions();
    }

    public void resetPositions() {
        // Zonas 1..6 del equipo A (izquierda, mirando a la red)
        float[][] a = {
                {1.6f, 7.0f}, {7.8f, 7.0f}, {7.8f, 4.5f},
                {7.8f, 2.0f}, {1.6f, 2.0f}, {1.6f, 4.5f}};
        for (int i = 0; i < 6; i++) {
            players[i][0] = a[i][0];
            players[i][1] = a[i][1];
            players[i + 6][0] = 18f - a[i][0];
            players[i + 6][1] = 9f - a[i][1];
        }
        ball[0] = 8.1f;
        ball[1] = 4.5f;
    }

    public String toJson() {
        try {
            JSONObject o = new JSONObject();
            JSONArray ps = new JSONArray();
            for (float[] p : players) ps.put(new JSONArray().put(p[0]).put(p[1]));
            o.put("players", ps);
            o.put("ball", new JSONArray().put(ball[0]).put(ball[1]));
            JSONArray ds = new JSONArray();
            for (Drawing d : drawings) {
                JSONObject jo = new JSONObject();
                jo.put("arrow", d.arrow);
                jo.put("color", d.color);
                jo.put("width", d.width);
                JSONArray pts = new JSONArray();
                for (float[] p : d.pts) pts.put(new JSONArray().put(p[0]).put(p[1]));
                jo.put("pts", pts);
                ds.put(jo);
            }
            o.put("drawings", ds);
            JSONArray is = new JSONArray();
            for (Icon ic : icons) {
                is.put(new JSONObject().put("type", ic.type).put("x", ic.x).put("y", ic.y));
            }
            o.put("icons", is);
            return o.toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    public static BoardState fromJson(String json) {
        BoardState s = new BoardState();
        if (json == null || json.isEmpty()) return s;
        try {
            JSONObject o = new JSONObject(json);
            JSONArray ps = o.optJSONArray("players");
            if (ps != null) {
                for (int i = 0; i < Math.min(12, ps.length()); i++) {
                    JSONArray p = ps.getJSONArray(i);
                    s.players[i][0] = (float) p.getDouble(0);
                    s.players[i][1] = (float) p.getDouble(1);
                }
            }
            JSONArray b = o.optJSONArray("ball");
            if (b != null) {
                s.ball[0] = (float) b.getDouble(0);
                s.ball[1] = (float) b.getDouble(1);
            }
            JSONArray ds = o.optJSONArray("drawings");
            if (ds != null) {
                for (int i = 0; i < ds.length(); i++) {
                    JSONObject jo = ds.getJSONObject(i);
                    Drawing d = new Drawing();
                    d.arrow = jo.optBoolean("arrow", false);
                    d.color = jo.optInt("color", 0xFF000000);
                    d.width = (float) jo.optDouble("width", 0.09);
                    JSONArray pts = jo.optJSONArray("pts");
                    if (pts != null) {
                        for (int j = 0; j < pts.length(); j++) {
                            JSONArray p = pts.getJSONArray(j);
                            d.pts.add(new float[]{(float) p.getDouble(0), (float) p.getDouble(1)});
                        }
                    }
                    if (d.pts.size() >= 2) s.drawings.add(d);
                }
            }
            JSONArray is = o.optJSONArray("icons");
            if (is != null) {
                for (int i = 0; i < is.length(); i++) {
                    JSONObject jo = is.getJSONObject(i);
                    s.icons.add(new Icon(jo.optInt("type", 0),
                            (float) jo.optDouble("x", 9), (float) jo.optDouble("y", 4.5)));
                }
            }
        } catch (JSONException ignored) {
            // Estado corrupto: se devuelve el inicial
        }
        // Desde la 1.5 nadie invade la mitad contraria: las jugadas
        // guardadas antes se sanean al cargarlas (el banquillo vale).
        PlayerBounds.sanitize(s.players);
        return s;
    }
}
