package cn.local.parcels;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Art extends View {
  final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
  final String icon;
  final int color;

  Art(Context ctx, String type, int ink) {
    super(ctx);
    icon = type;
    color = ink;
  }

  void face(Canvas c, int ink, float... xy) {
    pen.setColor(ink);
    pen.setStyle(Paint.Style.FILL);
    Path p = new Path();
    p.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
    p.close();
    c.drawPath(p, pen);
  }

  void line(Canvas c, int ink, float w, float... xy) {
    pen.setColor(ink);
    pen.setStyle(Paint.Style.STROKE);
    pen.setStrokeCap(Paint.Cap.ROUND);
    pen.setStrokeJoin(Paint.Join.ROUND);
    pen.setStrokeWidth(w);
    Path p = new Path();
    p.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
    c.drawPath(p, pen);
  }

  void dot(Canvas c, int ink, float x, float y, float r) {
    pen.setStyle(Paint.Style.FILL);
    pen.setColor(ink);
    c.drawCircle(x, y, r, pen);
  }

  void spark(Canvas c, int ink, float x, float y, float s) {
    face(
        c, ink, x, y - s, x + s * .25f, y - s * .25f, x + s, y, x + s * .25f, y + s * .25f, x,
        y + s, x - s * .25f, y + s * .25f, x - s, y, x - s * .25f, y - s * .25f);
  }

  @Override
  protected void onDraw(Canvas c) {
    super.onDraw(c);
    boolean big = icon.equals("box");
    float size = Math.min(getWidth() / (big ? 150f : 24f), getHeight() / (big ? 120f : 24f));
    if (icon.equals("settings") || icon.equals("refresh") || icon.equals("plus")) size *= .65f;
    c.translate(
        (getWidth() - size * (big ? 150 : 24)) / 2, (getHeight() - size * (big ? 120 : 24)) / 2);
    c.scale(size, size);
    switch (icon) {
      case "box":
        dot(c, 0x14ffffff, 78, 59, 53);
        dot(c, 0x16ffffff, 78, 59, 44);
        pen.setColor(0x44083027);
        c.drawOval(23, 91, 131, 105, pen);
        face(c, 0xffffdf99, 32, 40, 79, 23, 120, 40, 73, 59);
        face(c, 0xfff9b357, 32, 40, 73, 59, 73, 103, 32, 82);
        face(c, 0xffe98b37, 73, 59, 120, 40, 120, 82, 73, 103);
        face(c, 0xfffff6d8, 50, 33.5f, 62, 29, 103, 47, 91, 52);
        face(c, 0xffffdfa1, 91, 52, 103, 47, 103, 63, 100, 62, 97, 66, 94, 65, 91, 68);
        face(c, 0xfffff6d8, 39, 58, 62, 69, 62, 84, 39, 73);
        for (int i = 0; i < 8; i++)
          line(
              c,
              0xff865527,
              i % 3 == 0 ? 1.8f : 1,
              42 + i * 2.4f,
              63 + i * 1.14f,
              42 + i * 2.4f,
              71 + i * 1.14f);
        dot(c, 0xff076550, 113, 84, 19);
        dot(c, 0xffb4f6cb, 113, 84, 16);
        line(c, 0xff00664c, 3.5f, 106, 84, 111, 89, 120, 79);
        spark(c, 0xffffdd88, 25, 27, 8);
        spark(c, 0xffdefff1, 125, 21, 6);
        spark(c, 0xffc4edc2, 15, 70, 4);
        break;
      case "settings":
        for (int i = 0; i < 3; i++) {
          int y = 5 + i * 7;
          line(c, color, 1.8f, 3, y, 21, y);
          dot(c, color, i == 1 ? 15 : 9, y, 2.9f);
        }
        break;
      case "refresh":
        line(c, color, 2, 20, 4, 20, 10, 14, 10);
        c.drawArc(4, 4, 20, 20, 23, 312, false, pen);
        break;
      case "plus":
        line(c, color, 2.2f, 4, 12, 20, 12);
        line(c, color, 2.2f, 12, 4, 12, 20);
        break;
      case "pin":
        line(c, color, 2, 6, 13, 12, 21, 18, 13);
        c.drawArc(5, 2, 19, 16, 34, -248, false, pen);
        dot(c, color, 12, 9, 2.4f);
        break;
      case "on":
        dot(c, color, 12, 12, 11);
        line(c, Color.WHITE, 2.2f, 6.5f, 12, 10.5f, 16, 17.5f, 8.5f);
        break;
      case "off":
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(1.65f);
        pen.setColor(color);
        c.drawCircle(12, 12, 10, pen);
        break;
    }
  }
}
