package cn.local.parcels;

import android.content.*;
import android.database.Cursor;
import android.provider.Telephony;
import java.util.*;
import org.json.*;

final class Local {
  private final Context app;
  final SharedPreferences store;
  final Book book = new Book();
  // Suppress re-import of edited or removed entries without retaining their contents.
  final Set<String> seen;
  long scanned;
  int days;
  boolean manual;
  Rules rules;

  Local(Context ctx) {
    app = ctx.getApplicationContext();
    store = app.getSharedPreferences("parcels", Context.MODE_PRIVATE);
    scanned = store.getLong("scanned", 0);
    days = store.getInt("days", 14);
    manual = store.getBoolean("manual", false);
    rules = new Rules(store.getString("prefixes", ""), store.getString("aliases", ""));
    seen = new HashSet<>(store.getStringSet("seen", Collections.emptySet()));
    try {
      JSONArray rows = new JSONArray(store.getString("items", "[]"));
      for (int i = 0; i < rows.length(); i++) {
        JSONArray row = rows.getJSONArray(i);
        Book.Item p =
            new Book.Item(
                row.getString(0),
                row.getString(1),
                row.getString(2),
                row.getLong(3),
                row.getBoolean(4));
        p.last = row.getLong(5);
        p.done = row.getLong(6);
        p.category = row.optInt(7, 0);
        book.items.add(p);
      }
    } catch (JSONException ex) {
      throw new IllegalStateException(ex);
    }
  }

  void save() {
    JSONArray rows = new JSONArray();
    for (Book.Item p : book.items)
      rows.put(
          new JSONArray()
              .put(p.code)
              .put(p.carrier)
              .put(p.place)
              .put(p.first)
              .put(p.reminder)
              .put(p.last)
              .put(p.done)
              .put(p.category));
    store
        .edit()
        .putString("items", rows.toString())
        .putLong("scanned", scanned)
        .putStringSet("seen", new HashSet<>(seen))
        .apply();
    Counts.update(app, book);
  }

  void accept(List<Book.Item> batch, long now) {
    for (Book.Item item : batch) seen.add(item.source);
    String cutoff = String.valueOf(now - 30 * Book.DAY);
    seen.removeIf(k -> k.compareTo(cutoff) < 0);
    scanned = now;
  }

  static List<Book.Item> inbox(
      ContentResolver resolver, long since, long until, Set<String> known, Rules rules) {
    ArrayList<Book.Item> results = new ArrayList<>();
    try (Cursor c =
        resolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            new String[] {"body", "date", "_id"},
            "date >= ? AND date <= ?",
            new String[] {String.valueOf(since), String.valueOf(until)},
            "date ASC")) {
      if (c == null) throw new IllegalStateException();
      while (c.moveToNext()) {
        String key = c.getLong(1) + ":" + c.getLong(2);
        if (known.contains(key)) continue;
        Book.Item p = Book.parse(c.getString(0), c.getLong(1), rules);
        if (p != null) {
          p.source = key;
          results.add(p);
        }
      }
    }
    return results;
  }
}
