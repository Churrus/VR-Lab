package br.com.vrlab;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

final class BrowserRules {
    static final String HOME="https://www.google.com/";
    static boolean allowed(String s){
        try { URI u=new URI(s); return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getRawUserInfo()==null; }
        catch(Exception e){return false;}
    }
    static String navigate(String text){
        String s=text.trim();if(s.isEmpty())return HOME;
        if(s.length()>2048)throw new IllegalArgumentException("Endereço muito longo");
        if(s.matches("(?i)^[a-z][a-z0-9+.-]*:.*")){
            if(!allowed(s))throw new IllegalArgumentException("Use um endereço HTTPS");return s;
        }
        if(!s.matches(".*\\s.*")&&s.contains(".")&&allowed("https://"+s))return "https://"+s;
        try{return "https://www.google.com/search?q="+URLEncoder.encode(s,"UTF-8");}catch(java.io.UnsupportedEncodingException e){throw new AssertionError(e);}
    }
}
