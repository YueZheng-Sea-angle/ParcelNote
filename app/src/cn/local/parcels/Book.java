package cn.local.parcels;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

final class Book {
  static final long DAY = 86400000L;

  static final class Item {
    String code, carrier, place;
    String source = "";
    int category;

    String cabinet() {
      Matcher m = CABINET.matcher(place);
      return m.find() ? m.group(1) : "";
    }

    boolean locker() {
      if (category != 0) return category == 1;
      return carrier.contains("近邻宝")
          || place.contains("近邻宝")
          || (code.matches("[0-9]{4}-?[0-9]{4}")
              && !cabinet().isEmpty()
              && !carrier.contains("丰巢")
              && !place.contains("丰巢"));
    }

    String key() {
      return code.matches("[0-9]{4}-[0-9]{4}") ? code.replace("-", "") : code;
    }

    String display() {
      return locker() ? key() : code;
    }

    String destination() {
      if (!locker()) return place.isEmpty() ? "取件点未注明" : place;
      Matcher m = CABINET.matcher(place);
      if (!m.find()) return "近邻宝 · 柜号未注明";
      return "近邻宝  " + m.group(1) + "号柜" + (m.group(2) == null ? "" : "  " + m.group(2));
    }

    long first, last, done;
    boolean reminder;

    Item(String c, String from, String where, long t, boolean r) {
      code = c;
      carrier = from;
      place = where;
      first = last = t;
      reminder = r;
    }
  }

  final ArrayList<Item> items = new ArrayList<>();
  private static final Pattern CABINET =
      Pattern.compile("([0-9]+|[A-Za-z]|[一二三四五六七八九十]+)号柜(?:[,(、-]?([Pp][0-9]+))?");
  private static final Pattern MANUAL_LOCKER =
      Pattern.compile("^(?:近邻宝)?([0-9]+号柜(?:[Pp][0-9]+)?)[,:]*([0-9]{4}-?[0-9]{4})$");
  private static final String TOKEN =
      "(?:[A-Za-z0-9]{1,6}(?:-[A-Za-z0-9]{1,8}){1,3}|[A-Za-z0-9]{4,10})";
  private static final Pattern MANUAL = Pattern.compile("^" + TOKEN + "$");
  private static final Pattern CODE =
      after("(?:取(?:件|货|包裹|快递)?(?:密)?码|提货码|开柜码|取件密码|凭(?:借)?(?:此码)?|取件(?!码)|取货(?!码)|密码)");

  static Pattern after(String prefix) {
    return Pattern.compile(
        prefix + "(?:是|为|如下)?[:「【《『\\[“\\\"'()#]*(" + TOKEN + ")(?![A-Za-z0-9-])");
  }

  private static final Pattern BAD =
      Pattern.compile(
          "验证码|校验码|动态码|动态密码|登录码|核销码|付款码|取餐|外卖|取票|电影票|已取走|已被取出|您已取件|取件成功|已退回|已退件|已出库|已成功取出|已被领取|已领取成功");
  private static final Pattern CONTEXT =
      Pattern.compile("快递|速递|包裹|快件|驿站|取件码|丰巢|近邻宝|菜鸟|自提柜|快柜|物流|快运|邮政|顺丰|云柜|智能柜");
  private static final Pattern BRAND = Pattern.compile("[【\\[]([^】\\]]{2,14})[】\\]]");
  private static final Pattern CARRIER =
      Pattern.compile("韵达|申通|中通|圆通|顺丰|极兔|京东|邮政|德邦|百世|天天快递|菜鸟|丰巢|近邻宝|EMS|云柜|兔喜|快宝|妈妈驿站");
  private static final Pattern REMINDER = Pattern.compile("滞留|未取|尽早|超时|逾期|等您|提醒|保管|催取");
  private static final String LOC =
      "(?:驿站|代收点|服务站|快递站|自提点|服务中心|收发室|自提站|门卫室|快递超市|便利店|[0-9A-Za-z一二三四五六七八九十]+号柜|快递柜|智能柜|自提柜|丰巢柜|快递点)(?:[A-Za-z0-9-]{1,8}号柜)?(?:[A-Za-z][0-9]+)?";
  private static final Pattern PLACE =
      Pattern.compile(
          "(?:已送达|已到达|已存入|已放入|已放至|已存放在|已在|存放于|前往|请到|请至|到|至|在)([^,。;:!？?【】]{0,38}?" + LOC + ")");
  private static final Pattern LOCKER =
      Pattern.compile("(?:[A-Za-z0-9]+号柜(?:[A-Za-z][0-9]+)?|菜鸟驿站|丰巢快递柜|京东服务站|妈妈驿站)");

  static String clean(String s) {
    return Normalizer.normalize(s, Normalizer.Form.NFKC)
        .replaceAll("[‐‑–—−﹣]", "-")
        .replaceAll("[\\s\\u00a0\\u200b]+", "");
  }

  static boolean valid(String c) {
    return MANUAL.matcher(c).matches()
        && c.length() <= 20
        && c.matches(".*[0-9].*")
        && c.replace("-", "").length() >= 4
        && !c.matches("1[3-9]\\d{9}");
  }

  static Item parse(String raw, long t) {
    return parse(raw, t, Rules.DEFAULT);
  }

  static Item parse(String raw, long t, Rules rules) {
    if (raw == null || raw.length() > 8192) return null;
    String s = clean(raw);
    if (BAD.matcher(s).find()) return null;
    boolean standard = CONTEXT.matcher(s).find();
    if (!standard && rules.custom == null) return null;
    Matcher m = standard ? CODE.matcher(s) : rules.custom.matcher(s);
    if (standard && rules.custom != null && !m.find()) m = rules.custom.matcher(s);
    m.reset();
    String code = null;
    while (m.find()) {
      String c = m.group(1);
      if (!valid(c) || s.substring(m.end()).matches("^(?:号柜|号楼|号架|天|小时|分钟|元|月|日|点|楼|层|号门).*"))
        continue;
      code = c;
      break;
    }
    if (code == null) return null;
    String brand = "快递";
    Matcher tag = BRAND.matcher(s), other = CARRIER.matcher(s);
    if (tag.find()
        && (CARRIER.matcher(tag.group(1)).find()
            || tag.group(1).matches(".*(?:快递|速递|快运|物流|驿站|快柜).*"))) brand = tag.group(1);
    else if (other.find()) brand = other.group();
    Matcher place = PLACE.matcher(s), fallback = LOCKER.matcher(s);
    String where = place.find() ? place.group(1) : fallback.find() ? fallback.group() : "";
    if (where.contains(code) || where.contains("取件码") || where.matches(".*[0-9]{11,}.*"))
      where = "";
    if (code.matches("[0-9]{4}-?[0-9]{4}")) {
      Matcher box = CABINET.matcher(s);
      if (box.find()) {
        String ref = box.group(1) + "号柜" + (box.group(2) == null ? "" : box.group(2));
        if (!where.contains(ref)) {
          Matcher existing = CABINET.matcher(where);
          where = existing.find() ? where.substring(0, existing.start()) + ref : where + ref;
        }
      }
    }
    return new Item(code, brand, where, t, REMINDER.matcher(s).find());
  }

  static List<Item> pasted(String input, long time) {
    return pasted(input, time, Rules.DEFAULT);
  }

  static List<Item> pasted(String input, long time, Rules rules) {
    ArrayList<Item> out = new ArrayList<>();
    for (String part : input.split("\\r?\\n|(?=【)")) {
      String s = clean(part);
      if (s.isEmpty()) continue;
      Item p = valid(s) ? new Item(s, "手动添加", "", time, false) : parse(s, time, rules);
      Matcher manual = MANUAL_LOCKER.matcher(s);
      if (manual.matches()) p = new Item(manual.group(2), "近邻宝", manual.group(1), time, false);
      if (p != null) out.add(p);
    }
    return out;
  }

  static String family(String name) {
    Matcher m = CARRIER.matcher(name);
    return m.find() ? m.group() : "";
  }

  // Preserve the first arrival and the user's checkmark when a reminder is received.
  int merge(List<Item> batch) {
    int added = 0;
    for (Item n : batch) {
      Item match = null;
      long best = Long.MAX_VALUE;
      for (Item p : items) {
        if (!p.key().equalsIgnoreCase(n.key())) continue;
        if (!p.locker()
            && !n.locker()
            && !p.place.isEmpty()
            && !n.place.isEmpty()
            && !p.place.equals(n.place)) continue;
        if (p.locker() != n.locker() && !p.place.isEmpty() && !n.place.isEmpty()) continue;
        if (!p.cabinet().isEmpty() && !n.cabinet().isEmpty() && !p.cabinet().equals(n.cabinet()))
          continue;
        String a = family(p.carrier), b = family(n.carrier);
        if (!a.isEmpty() && !b.isEmpty() && !a.equals(b) && !(p.locker() && n.locker())) continue;
        long gap = Math.max(0, Math.max(n.first - p.last, p.first - n.first));
        long window = n.reminder ? 10 * DAY : 7 * DAY;
        if (p.done > 0 && !n.reminder && n.first > p.done + DAY) continue;
        if (gap <= window && gap < best) {
          match = p;
          best = gap;
        }
      }
      if (match == null) {
        items.add(n);
        added++;
      } else {
        if (match.place.isEmpty()
            || (match.cabinet().isEmpty() && !n.cabinet().isEmpty())
            || (n.locker()
                && n.destination().matches(".*[Pp][0-9]+$")
                && !match.destination().matches(".*[Pp][0-9]+$"))) match.place = n.place;
        if (match.carrier.equals("手动添加") || match.carrier.equals("快递")) match.carrier = n.carrier;
        match.first = Math.min(match.first, n.first);
        match.last = Math.max(match.last, n.first);
        match.reminder |= n.reminder;
      }
    }
    return added;
  }

  ArrayList<Item> list(boolean done) {
    ArrayList<Item> out = new ArrayList<>();
    for (Item p : items) if ((p.done != 0) == done) out.add(p);
    out.sort((a, b) -> done ? Long.compare(b.done, a.done) : Long.compare(a.first, b.first));
    return out;
  }
}
