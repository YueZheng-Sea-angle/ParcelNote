package cn.local.parcels;

import java.util.*;
import java.util.regex.Pattern;

// Literal phrases only. User input is never executed as a regular expression.
final class Rules {
  static final Rules DEFAULT = new Rules("", "");
  private final Map<String, String> names = new LinkedHashMap<>();
  final Pattern custom;

  Rules(String prefixes, String aliases) {
    List<String> quoted = new ArrayList<>();
    for (String line : prefixes.split("[,，\n]")) {
      String word = Book.clean(line);
      if (word.isEmpty()) continue;
      if (word.length() < 2 || word.length() > 18 || quoted.size() >= 12)
        throw new IllegalArgumentException("最多 12 个提示词，每个 2 至 18 个字");
      quoted.add(Pattern.quote(word));
    }
    custom = quoted.isEmpty() ? null : Book.after("(?:" + String.join("|", quoted) + ")");
    for (String line : aliases.split("\n")) {
      if (line.trim().isEmpty()) continue;
      String[] pair = line.replace('＝', '=').split("=", -1);
      if (pair.length != 2
          || pair[0].trim().isEmpty()
          || pair[1].trim().isEmpty()
          || pair[0].length() > 48
          || pair[1].length() > 32
          || names.size() >= 30) throw new IllegalArgumentException("地点请按 原名=简称 填写，每行一组，最多 30 组");
      names.put(Book.clean(pair[0]), pair[1].trim());
    }
  }

  String alias(String place) {
    String best = "";
    for (String key : names.keySet())
      if (key.length() > best.length() && Book.clean(place).contains(key)) best = key;
    return best.isEmpty() ? place : names.get(best);
  }
}
