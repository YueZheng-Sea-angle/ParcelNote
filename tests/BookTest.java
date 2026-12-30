package cn.local.parcels;

import java.util.*;

public class BookTest {
  // Fictional examples only. Never paste private notifications in tests.
  static final String[] samples = {
    "【圆通速递】请凭2-4-0101到青桃北门驿站取件。",
    "【圆通速递】超时未取，包裹代签收保管，请凭2-4-0101到青桃北门驿站领取。",
    "【中通快递】包裹已在云朵园区3号柜滞留，请取件00112233",
    "【近邻宝】凭「4455-6677」到东门驿站9号柜P2取件",
    "【京东快递】取件码B-8-0202，快件尾号0000已送达西门服务站。",
    "【申通快递】凭11-2-0303至青桃北门驿站取件。"
  };

  static void ok(boolean b) {
    if (!b) throw new AssertionError();
  }

  public static void main(String[] args) {
    Book book = new Book();
    long t = 1700000000000L;
    List<Book.Item> items = Book.pasted(String.join("\n", samples), t);
    ok(items.size() == 6);
    ok(book.merge(items) == 5);
    Book.Item first = book.items.get(0);
    ok(first.reminder && first.place.equals("青桃北门驿站"));
    ok(book.items.get(1).display().equals("00112233"));
    ok(book.items.get(2).display().equals("44556677"));
    ok(book.items.get(2).destination().endsWith("9号柜  P2"));
    ok(book.items.get(3).display().equals("B-8-0202"));
    ok(book.items.get(4).display().equals("11-2-0303"));
    first.done = t + 100;
    ok(book.merge(Book.pasted(samples[1], t + 2 * Book.DAY)) == 0 && book.list(true).size() == 1);
    ok(book.merge(Book.pasted(samples[0], t + 18 * Book.DAY)) == 1);
    ok(book.merge(Book.pasted(samples[0].replace("北门", "南门"), t)) == 1);
    ok(book.merge(Book.pasted("9号柜 44556677", t)) == 0);
    ok(book.merge(Book.pasted("8号柜 44556677", t)) == 1);
    ok(
        book.merge(Book.pasted(samples[2].replace("00112233", "44556677").replace("3号柜", "9号柜"), t))
            == 0);
    for (String bad :
        new String[] {
          "验证码000000",
          "【快递】登录验证码000000，凭000000登录",
          "【快递】订单尾号0000已签收",
          "【近邻宝】快递已取走，取件码00112233",
          "【外卖】凭0000取餐",
          "包裹到3号柜，尾号0000",
          "【快递】请凭10000000000取件"
        }) ok(Book.parse(bad, t) == null);
    ok(Book.parse("【菜鸟驿站】取件码：Ａ－１－００２３", t).code.equals("A-1-0023"));
    ok(Book.parse("【快递】到云朵驿站（23号柜，P2）取件00000001", t).cabinet().equals("23"));
    Rules r = new Rules("领包号,提件口令", "北门=北区\n青桃北门驿站=小北");
    ok(r.alias(first.place).equals("小北"));
    ok(Book.parse("领包号：A-1-0001", t, r).display().equals("A-1-0001"));
    ok(Book.parse("验证码，领包号0000", t, r) == null);
    ok(Book.parse("领包号0000", t, new Rules(".*", "")) == null);
    try {
      new Rules("", "无分隔符");
      throw new AssertionError();
    } catch (IllegalArgumentException expected) {
    }
    System.out.println("ParcelNote parser and merge tests passed");
  }
}
