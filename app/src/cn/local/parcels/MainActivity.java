package cn.local.parcels;

import static android.view.ViewGroup.LayoutParams.*;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.ClipboardManager;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

public final class MainActivity extends Activity {
  int BG = 0xfff5f7f4,
      INK = 0xff182f29,
      GREEN = 0xff006b54,
      MUTED = 0xff586c66,
      WHITE = 0xffffffff,
      MINT = 0xffe4f3ea,
      BORDER = 0xffe2e8e3;
  boolean dark;
  int accent = 0xff9b4e12;
  static final String SMS = Manifest.permission.READ_SMS;
  Local local;
  boolean history, scanning, failed, requested;
  int recent = -1;
  LinearLayout page;
  ScrollView scroll;
  FrameLayout root;
  final Handler main = new Handler(Looper.getMainLooper());

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    dark =
        (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    if (dark) {
      BG = 0xff101c19;
      INK = 0xffedf7f2;
      GREEN = 0xff82e3bf;
      MUTED = 0xffabc1ba;
      WHITE = 0xff1b2b27;
      MINT = 0xff273b35;
      BORDER = 0xff314740;
      accent = 0xffffbc77;
    }
    local = new Local(this);
    if (state != null) history = state.getBoolean("history");
    root = new FrameLayout(this);
    root.setBackgroundColor(BG);
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
      root.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            Insets bars =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
          });
    }
    scroll = new ScrollView(this);
    scroll.setVerticalScrollBarEnabled(false);
    page = col();
    page.setPadding(dp(18), dp(10), dp(18), dp(48));
    scroll.addView(page, new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
    root.addView(scroll);
    setContentView(root);
    render();
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putBoolean("history", history);
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (allowed() && !local.manual) scan(false);
    else render();
  }

  @Override
  protected void onDestroy() {
    main.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    if ("cn.local.parcels.SHOW_PENDING".equals(intent.getAction())) {
      history = false;
      render();
      scroll.scrollTo(0, 0);
    }
  }

  boolean allowed() {
    return checkSelfPermission(SMS) == PackageManager.PERMISSION_GRANTED;
  }

  void permit() {
    if (allowed()) {
      scan(true);
      return;
    }
    if (local.store.getBoolean("asked", false) && !shouldShowRequestPermissionRationale(SMS)) {
      new AlertDialog.Builder(this)
          .setTitle("开启短信读取权限")
          .setMessage("在应用信息的权限管理里允许读取短信，回来后会自动扫描。若系统没有提供这个选项，可以点右上角的加号粘贴短信。")
          .setPositiveButton(
              "应用信息",
              (d, w) -> {
                try {
                  startActivity(
                      new Intent(
                          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          Uri.parse("package:" + getPackageName())));
                } catch (ActivityNotFoundException ex) {
                  toast("请在系统设置中打开应用权限");
                }
              })
          .setNegativeButton("取消", null)
          .show();
      return;
    }
    local.store.edit().putBoolean("asked", true).apply();
    requested = true;
    requestPermissions(new String[] {SMS}, 41);
  }

  @Override
  public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(request, permissions, results);
    if (request == 41) {
      requested = false;
      if (allowed()) scan(false);
      else {
        render();
        toast("未获短信权限，仍可粘贴短信或输入取件码");
      }
    }
  }

  void scan(boolean explicit) {
    if (scanning || requested) return;
    if (!allowed()) {
      if (local.manual) settings();
      else permit();
      return;
    }
    long now = System.currentTimeMillis();
    long since = now - local.days * Book.DAY;
    Set<String> known = new HashSet<>(local.seen);
    Rules rules = local.rules;
    scanning = true;
    failed = false;
    render();
    new Thread(
            () -> {
              List<Book.Item> batch;
              try {
                batch = Local.inbox(getContentResolver(), since, now, known, rules);
              } catch (RuntimeException ex) {
                batch = null;
              }
              final List<Book.Item> result = batch;
              main.post(
                  () -> {
                    if (isDestroyed() || isFinishing()) return;
                    scanning = false;
                    failed = result == null || !allowed();
                    if (!failed) {
                      recent = local.book.merge(result);
                      local.accept(result, now);
                      local.save();
                      if (explicit || recent > 0)
                        toast(recent > 0 ? "新增 " + recent + " 件待取快递" : "没有发现新的取件码");
                    }
                    render();
                  });
            },
            "inbox-scan")
        .start();
  }

  int dp(float v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }

  LinearLayout col() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  LinearLayout.LayoutParams flex() {
    return new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
  }

  void gap(LinearLayout l, int w, int h) {
    l.addView(new Space(this), lp(dp(w), dp(h)));
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  TextView label(String s, float size, int color, boolean bold) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(color);
    if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL), Typeface.BOLD);
    v.setIncludeFontPadding(false);
    return v;
  }

  GradientDrawable bg(int color, int radius, int stroke) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(radius));
    if (stroke != 0) g.setStroke(dp(1), stroke);
    return g;
  }

  void button(View v, int color, int radius, int border, View.OnClickListener click) {
    v.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(0x24006046), bg(color, radius, border), bg(WHITE, radius, 0)));
    v.setOnClickListener(click);
    v.setFocusable(true);
  }

  Art icon(String name, String a11y, View.OnClickListener click) {
    Art v = new Art(this, name, GREEN);
    v.setContentDescription(a11y);
    button(v, WHITE, 16, BORDER, click);
    return v;
  }

  TextView action(String s, View.OnClickListener click) {
    TextView v = label(s, 15, Color.WHITE, true);
    v.setGravity(Gravity.CENTER);
    pad(v, 12, 13);
    button(v, 0xff006b54, 14, 0, click);
    return v;
  }

  String fmt(long t, String pattern) {
    return new SimpleDateFormat(pattern, Locale.CHINA).format(new Date(t));
  }

  long days(long t) {
    ZoneId zone = ZoneId.systemDefault();
    return ChronoUnit.DAYS.between(
        Instant.ofEpochMilli(t).atZone(zone).toLocalDate(), LocalDate.now(zone));
  }

  String age(long t) {
    long d = days(t);
    return d < 1 ? "今天" : d == 1 ? "昨天" : d < 14 ? d + " 天前" : fmt(t, "M 月 d 日");
  }

  void toast(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  void render() {
    page.removeAllViews();
    List<Book.Item> pending = local.book.list(false), done = local.book.list(true);
    LinearLayout head = row();
    TextView brand = label("取件101", 24, INK, true);
    brand.setSingleLine(true);
    brand.setAutoSizeTextTypeUniformWithConfiguration(
        16, 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    head.addView(brand, new LinearLayout.LayoutParams(0, dp(44), 1));
    brand.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(icon("settings", "设置", v -> settings()), lp(dp(44), dp(44)));
    gap(head, 9, 0);
    if (!local.manual) {
      head.addView(icon("refresh", "扫描短信", v -> scan(true)), lp(dp(44), dp(44)));
      gap(head, 9, 0);
    }
    head.addView(icon("plus", "添加取件码", v -> paste()), lp(dp(44), dp(44)));
    page.addView(head);
    gap(page, 0, 15);
    LinearLayout hero = row();
    hero.setBackground(bg(0xff00664f, 24, 0));
    hero.setPadding(dp(21), dp(14), dp(4), dp(16));
    LinearLayout left = col();
    int lockers = 0;
    for (Book.Item p : pending) if (p.locker()) lockers++;
    left.addView(label("待取包裹", 14, 0xffdbf8e7, true));
    LinearLayout count = row();
    count.setGravity(Gravity.BOTTOM);
    TextView num = label(String.valueOf(pending.size()), 48, Color.WHITE, true);
    count.addView(num);
    gap(count, 7, 0);
    TextView unit = label("件", 17, Color.WHITE, true);
    unit.setPadding(0, 0, 0, dp(7));
    count.addView(unit);
    left.addView(count);
    gap(left, 0, 2);
    if (!pending.isEmpty()) {
      left.addView(
          label(
              "驿站 " + (pending.size() - lockers) + "   ·   近邻宝 " + lockers, 14, Color.WHITE, true));
      gap(left, 0, 6);
    }
    String status =
        scanning
            ? "正在扫描短信…"
            : local.manual
                ? "手动添加模式"
                : !allowed()
                    ? "未开启短信扫描"
                    : failed
                        ? "扫描失败，请重试"
                        : local.scanned == 0 ? "等待首次扫描" : fmt(local.scanned, "HH:mm") + "  已扫描短信";
    left.addView(label(status, 12, 0xffc1ebd9, false));
    hero.addView(left, flex());
    hero.addView(
        new Art(this, "box", 0),
        lp(dp(getResources().getConfiguration().screenWidthDp < 360 ? 112 : 144), dp(114)));
    page.addView(hero, lp(MATCH_PARENT, WRAP_CONTENT));
    if (!local.manual && (!allowed() || failed)) {
      gap(page, 0, 13);
      LinearLayout notice = col();
      notice.setBackground(bg(WHITE, 19, BORDER));
      pad(notice, 17, 16);
      notice.addView(label(failed && allowed() ? "暂时无法读取短信" : "打开应用，自动整理取件码", 16, INK, true));
      gap(notice, 0, 6);
      TextView hint =
          label(
              failed && allowed()
                  ? "请检查系统的短信读取权限，或点右上角 ＋ 粘贴短信。"
                  : "授权后可读取收件箱中的所有短信。每次打开只在本机扫描最近 " + local.days + " 天，不保存短信原文，不联网。",
              14,
              MUTED,
              false);
      hint.setLineSpacing(dp(3), 1);
      notice.addView(hint);
      gap(notice, 0, 13);
      notice.addView(
          action(allowed() ? "重新扫描" : "允许读取短信", v -> permit()), lp(MATCH_PARENT, WRAP_CONTENT));
      if (!allowed()) {
        TextView skip = label("暂不开启，手动添加", 14, GREEN, true);
        skip.setGravity(Gravity.CENTER);
        pad(skip, 0, 12);
        button(
            skip,
            0,
            8,
            0,
            v -> {
              setManual(true);
              render();
            });
        gap(notice, 0, 4);
        notice.addView(skip, lp(MATCH_PARENT, WRAP_CONTENT));
      }
      page.addView(notice);
    }
    gap(page, 0, 17);
    LinearLayout tabs = row();
    tabs.setBackground(bg(dark ? MINT : 0xffe6ebe6, 15, 0));
    pad(tabs, 4, 4);
    tabs.addView(tab("待取  " + pending.size(), false), flex());
    tabs.addView(tab("已取  " + done.size(), true), flex());
    page.addView(tabs);
    List<Book.Item> visible = history ? done : pending;
    if (visible.isEmpty()) {
      gap(page, 0, 32);
      TextView lead =
          label(
              history
                  ? "还没有已取记录"
                  : scanning
                      ? "正在查找取件码…"
                      : !allowed() || failed
                          ? "清单还是空的"
                          : done.isEmpty() ? "暂未识别到取件码" : "清单已清空，快递都取齐了",
              17,
              INK,
              true);
      lead.setGravity(Gravity.CENTER);
      page.addView(lead, lp(MATCH_PARENT, WRAP_CONTENT));
      gap(page, 0, 9);
      TextView sub = label(history ? "取到包裹后，点取件码右侧的圆圈打钩。" : "有遗漏？点右上角 ＋ 补充取件码。", 14, MUTED, false);
      sub.setGravity(Gravity.CENTER);
      page.addView(sub, lp(MATCH_PARENT, WRAP_CONTENT));
    } else {
      if (history) {
        gap(page, 0, 14);
        page.addView(label("点击绿色对勾，移回待取", 13, MUTED, false));
        for (Book.Item p : done) {
          gap(page, 0, 10);
          page.addView(card(p), lp(MATCH_PARENT, WRAP_CONTENT));
        }
      } else {
        section(pending, true, lockers);
        section(pending, false, pending.size() - lockers);
      }
    }
  }

  TextView tab(String s, boolean selected) {
    boolean active = history == selected;
    TextView v = label(s, 15, active ? GREEN : MUTED, active);
    v.setGravity(Gravity.CENTER);
    pad(v, 4, 11);
    v.setSelected(active);
    button(
        v,
        active ? WHITE : 0,
        12,
        0,
        x -> {
          history = selected;
          render();
          scroll.scrollTo(0, 0);
        });
    return v;
  }

  void section(List<Book.Item> items, boolean locker, int size) {
    if (size == 0) return;
    gap(page, 0, 19);
    LinearLayout title = row();
    TextView heading = label(locker ? "近邻宝" : "驿站", 18, INK, true);
    title.addView(heading);
    gap(title, 8, 0);
    TextView badge =
        label(String.valueOf(size), 13, locker ? 0xff924710 : (dark ? 0xff00664f : GREEN), true);
    badge.setBackground(bg(locker ? 0xffffebcf : 0xffd9eee1, 9, 0));
    pad(badge, 8, 2);
    title.addView(badge);
    gap(title, 6, 0);
    TextView hint = label(locker ? "按柜号取件" : "取到后点圆圈打钩", 12, MUTED, false);
    hint.setGravity(Gravity.END);
    title.addView(hint, flex());
    page.addView(title);
    List<Book.Item> group = new ArrayList<>();
    for (Book.Item p : items) if (p.locker() == locker) group.add(p);
    if (locker) group.sort((a, b) -> Integer.compare(number(a.cabinet()), number(b.cabinet())));
    for (Book.Item p : group) {
      gap(page, 0, 9);
      page.addView(card(p), lp(MATCH_PARENT, WRAP_CONTENT));
    }
  }

  int number(String s) {
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return Integer.MAX_VALUE;
    }
  }

  LinearLayout card(Book.Item p) {
    boolean taken = p.done > 0, cabinet = p.locker();
    LinearLayout card = row();
    card.setBackground(bg(WHITE, 19, BORDER));
    card.setPadding(dp(5), dp(2), dp(6), dp(2));
    LinearLayout body = col();
    pad(body, 11, 11);
    button(body, 0, 16, 0, v -> details(p));
    LinearLayout meta = row();
    if (cabinet) {
      String location = p.destination().replace("近邻宝  ", "").replace("近邻宝 · ", "");
      TextView badge = label((history ? "近邻宝  " : "") + location, 15, 0xff8b430c, true);
      badge.setBackground(bg(0xffffefd9, 7, 0));
      pad(badge, 7, 3);
      meta.addView(badge);
    } else {
      meta.addView(new Art(this, "pin", GREEN), lp(dp(16), dp(16)));
      gap(meta, 4, 0);
      TextView loc = label(local.rules.alias(p.destination()), 14, GREEN, true);
      loc.setMaxLines(2);
      loc.setEllipsize(TextUtils.TruncateAt.END);
      meta.addView(loc, flex());
    }
    body.addView(meta);
    gap(body, 0, 4);
    TextView code = label(p.display(), 29, taken ? MUTED : INK, true);
    code.setMaxLines(1);
    code.setAutoSizeTextTypeUniformWithConfiguration(
        13, 29, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    code.setLetterSpacing(.025f);
    if (taken) code.setPaintFlags(code.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    body.addView(code, lp(MATCH_PARENT, dp(39)));
    gap(body, 0, 3);
    String when = taken ? age(p.done) + "已取" : age(p.first) + (p.reminder ? "  ·  催取提醒" : "");
    String alias = local.rules.alias(p.place);
    String carrier = cabinet && !alias.equals(p.place) ? alias + "  ·  " + p.carrier : p.carrier;
    TextView foot =
        label(
            carrier + "  ·  " + when,
            13,
            !taken && (p.reminder || days(p.first) >= 2) ? accent : MUTED,
            false);
    body.addView(foot);
    card.addView(body, flex());
    FrameLayout check = new FrameLayout(this);
    check.addView(
        new Art(this, taken ? "on" : "off", taken ? 0xff006b54 : 0xff86ac9d),
        new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));
    check.setContentDescription((taken ? "移回待取 " : "标记已取 ") + p.display());
    button(
        check,
        0,
        23,
        0,
        v -> {
          v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
          toggle(p);
        });
    card.addView(check, lp(dp(54), dp(68)));
    return card;
  }

  void toggle(Book.Item p) {
    p.done = p.done > 0 ? 0 : System.currentTimeMillis();
    local.save();
    render();
    toast(p.done > 0 ? "已取，剩余 " + local.book.list(false).size() + " 件" : "已移回待取");
  }

  void details(Book.Item p) {
    LinearLayout view = col();
    pad(view, 22, 20);
    view.addView(label(p.destination(), 19, GREEN, true));
    gap(view, 0, 5);
    if (p.locker() && !p.place.isEmpty()) view.addView(label(p.place, 14, MUTED, false));
    TextView code = label(p.display(), 38, INK, true);
    code.setGravity(Gravity.CENTER);
    code.setAutoSizeTextTypeUniformWithConfiguration(
        14, 42, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    code.setMaxLines(1);
    view.addView(code, lp(MATCH_PARENT, dp(88)));
    view.addView(label(p.carrier + "  ·  " + fmt(p.first, "M 月 d 日 HH:mm"), 14, MUTED, false));
    if (p.last != p.first)
      view.addView(label("最近提醒  " + fmt(p.last, "M 月 d 日 HH:mm"), 14, MUTED, false));
    if (p.done != 0) view.addView(label("已取时间  " + fmt(p.done, "M 月 d 日 HH:mm"), 14, MUTED, false));
    new AlertDialog.Builder(this)
        .setView(view)
        .setNegativeButton("编辑", (d, w) -> edit(p))
        .setNeutralButton(
            "复制码",
            (d, w) -> {
              ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
              ClipData clip = ClipData.newPlainText("取件码", p.display());
              PersistableBundle flags = new PersistableBundle();
              flags.putBoolean("android.content.extra.IS_SENSITIVE", true);
              clip.getDescription().setExtras(flags);
              clipboard.setPrimaryClip(clip);
              if (Build.VERSION.SDK_INT < 33) toast("取件码已复制");
            })
        .setPositiveButton(p.done == 0 ? "标记已取" : "移回待取", (d, w) -> toggle(p))
        .show();
  }

  void setManual(boolean manual) {
    local.manual = manual;
    failed = false;
    local.store.edit().putBoolean("manual", manual).apply();
  }

  EditText input(LinearLayout parent, String title, String value, String hint, int max) {
    gap(parent, 0, 12);
    parent.addView(label(title, 14, INK, true));
    EditText text = new EditText(this);
    text.setTextSize(16);
    text.setHint(hint);
    text.setText(value);
    text.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
    text.setMaxLines(4);
    text.setInputType(
        InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            | (max > 100 ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
    parent.addView(text, lp(MATCH_PARENT, WRAP_CONTENT));
    return text;
  }

  void confirm(String question, Runnable change) {
    new AlertDialog.Builder(this)
        .setTitle(question)
        .setMessage("仅删除本机清单记录，原短信不受影响。此操作无法撤销。")
        .setNegativeButton("取消", null)
        .setPositiveButton(
            "确认删除",
            (d, w) -> {
              change.run();
              local.save();
              render();
            })
        .show();
  }

  ScrollView wrap(View v) {
    ScrollView s = new ScrollView(this);
    s.addView(v);
    return s;
  }

  void edit(Book.Item p) {
    LinearLayout form = col();
    pad(form, 22, 8);
    EditText code = input(form, "取件码", p.display(), "输入取件码", 20);
    EditText place = input(form, "取件地点", p.place, "例如 西门驿站 或 3号柜 P2", 64);
    EditText carrier = input(form, "来源", p.carrier, "快递公司", 32);
    CheckBox locker = new CheckBox(this);
    locker.setText("近邻宝快递柜");
    locker.setChecked(p.locker());
    form.addView(locker);
    AlertDialog dlg =
        new AlertDialog.Builder(this)
            .setTitle("编辑记录")
            .setView(wrap(form))
            .setNegativeButton("取消", null)
            .setNeutralButton("删除", (d, w) -> confirm("删除这条记录？", () -> local.book.items.remove(p)))
            .setPositiveButton("保存", null)
            .create();
    dlg.show();
    dlg.getButton(DialogInterface.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              String value = Book.clean(code.getText().toString());
              if (!Book.valid(value)) {
                code.setError("请输入有效取件码");
                return;
              }
              p.category = locker.isChecked() ? 1 : 2;
              p.code = value;
              p.place = Book.clean(place.getText().toString());
              p.carrier = carrier.getText().toString().trim();
              if (p.carrier.isEmpty()) p.carrier = "快递";
              local.save();
              render();
              dlg.dismiss();
            });
  }

  void settings() {
    if (scanning) {
      toast("扫描完成后即可修改设置");
      return;
    }
    LinearLayout form = col();
    pad(form, 22, 12);
    Switch auto = new Switch(this);
    auto.setText("打开时扫描短信");
    auto.setChecked(!local.manual);
    auto.setMinHeight(dp(48));
    form.addView(auto);
    form.addView(label("关闭后只手动添加。系统短信权限可在应用信息中撤销。", 13, MUTED, false));
    gap(form, 0, 14);
    form.addView(label("扫描最近几天的短信", 14, INK, true));
    int[] options = {3, 7, 14, 30};
    RadioGroup range = new RadioGroup(this);
    range.setOrientation(LinearLayout.HORIZONTAL);
    for (int n : options) {
      RadioButton rb = new RadioButton(this);
      rb.setId(View.generateViewId());
      rb.setText(n + "");
      rb.setTextSize(14);
      range.addView(rb, new RadioGroup.LayoutParams(0, dp(48), 1));
      if (n == local.days) range.check(rb.getId());
    }
    form.addView(range);
    EditText aliases =
        input(form, "地点别名 · 每行一组", local.store.getString("aliases", ""), "北区快递服务中心=北门", 1800);
    EditText prefixes =
        input(form, "补充取件码提示词 · 逗号分隔", local.store.getString("prefixes", ""), "例如 领包号,提件口令", 260);
    form.addView(label("仅填写紧挨取件码的专用词。请勿使用“密码”等通用词。", 13, MUTED, false));
    gap(form, 0, 12);
    TextView clear = label("清空已取记录", 15, dark ? 0xffffab9b : 0xffac3328, true);
    pad(clear, 0, 13);
    form.addView(clear);
    gap(form, 0, 6);
    form.addView(
        label("取件101  ·  1.1.0  ·  MIT 许可\n识别结果仅存本机，无联网权限。桌面组件只显示数量，点按打开清单。", 13, MUTED, false));
    AlertDialog dlg =
        new AlertDialog.Builder(this)
            .setTitle("设置")
            .setView(wrap(form))
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create();
    clear.setOnClickListener(
        v -> {
          if (local.book.list(true).isEmpty()) {
            toast("没有已取记录");
            return;
          }
          confirm(
              "清空全部已取记录？",
              () -> {
                local.book.items.removeIf(p -> p.done != 0);
                dlg.dismiss();
              });
        });
    dlg.show();
    dlg.getButton(DialogInterface.BUTTON_POSITIVE)
        .setOnClickListener(
            v -> {
              String keys = prefixes.getText().toString(), names = aliases.getText().toString();
              try {
                local.rules = new Rules(keys, names);
              } catch (IllegalArgumentException err) {
                toast(err.getMessage());
                return;
              }
              local.days =
                  options[range.indexOfChild(range.findViewById(range.getCheckedRadioButtonId()))];
              local
                  .store
                  .edit()
                  .putInt("days", local.days)
                  .putString("prefixes", keys)
                  .putString("aliases", names)
                  .apply();
              setManual(!auto.isChecked());
              dlg.dismiss();
              render();
              if (!local.manual && allowed()) scan(false);
            });
  }

  void paste() {
    LinearLayout content = col();
    pad(content, 22, 14);
    TextView help = label("可粘贴多条快递短信，或每行输入一个取件码。近邻宝可输入「3号柜 00112233」。", 14, MUTED, false);
    help.setLineSpacing(dp(4), 1);
    content.addView(help);
    gap(content, 0, 9);
    EditText field = new EditText(this);
    field.setMinLines(3);
    field.setMaxLines(7);
    field.setTextSize(17);
    field.setHint("粘贴短信或输入取件码");
    field.setGravity(Gravity.TOP | Gravity.START);
    field.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(40000)});
    content.addView(field);
    AlertDialog dlg =
        new AlertDialog.Builder(this)
            .setTitle("添加取件码")
            .setView(content)
            .setNegativeButton("取消", null)
            .setPositiveButton("添加", null)
            .create();
    dlg.setOnShowListener(
        unused ->
            dlg.getButton(DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener(
                    v -> {
                      List<Book.Item> batch =
                          Book.pasted(
                              field.getText().toString(), System.currentTimeMillis(), local.rules);
                      if (batch.isEmpty()) {
                        field.setError("没找到取件码，请单独输入取件码");
                        return;
                      }
                      int added = local.book.merge(batch);
                      local.save();
                      history = false;
                      render();
                      scroll.scrollTo(0, 0);
                      dlg.dismiss();
                      toast("新增 " + added + " 件，合并 " + (batch.size() - added) + " 条重复提醒");
                    }));
    dlg.show();
  }
}
