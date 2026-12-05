package br.com.vrlab;
public final class BrowserRulesTest {
 public static void main(String[] args){
   assert BrowserRules.navigate(" ").equals(BrowserRules.HOME);
   assert BrowserRules.navigate("example.com/test").equals("https://example.com/test");
   assert BrowserRules.navigate("https://example.com/a?q=b").equals("https://example.com/a?q=b");
   assert BrowserRules.navigate("realidade virtual").equals("https://www.google.com/search?q=realidade+virtual");
   assert BrowserRules.navigate("ação").endsWith("a%C3%A7%C3%A3o");
   for(String bad:new String[]{"file:///data/x","javascript:alert(1)","intent://a","http://example.com","https://user:pass@example.com","content://a","https:///bad"}){
      assert !BrowserRules.allowed(bad);try{BrowserRules.navigate(bad);throw new AssertionError(bad);}catch(IllegalArgumentException ok){}
   }
   assert BrowserRules.allowed("https://www.google.com/");
   assert !BrowserRules.allowed("https://");
   System.out.println("BrowserRules OK");
 }
}
