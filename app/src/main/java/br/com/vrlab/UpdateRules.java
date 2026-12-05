package br.com.vrlab;

import java.security.MessageDigest;
import java.util.Locale;

final class UpdateRules {
    static final String REPO="https://github.com/Churrus/VR-Lab/releases/download/";
    static final long LIMIT=150L*1024*1024;
    static boolean validTag(String tag){return tag!=null&&tag.matches("v[0-9]+\\.[0-9]+\\.[0-9]+");}
    static boolean validDigest(String digest){return digest!=null&&digest.matches("[0-9a-fA-F]{64}");}
    static boolean newer(long remote,long installed){return remote>installed&&installed>0;}
    static boolean validSize(long size){return size>0&&size<=LIMIT;}
    static String url(String tag,String name){
        if(!validTag(tag)||!("update.json".equals(name)||"VR-Lab.apk".equals(name)))throw new IllegalArgumentException("Release inválido");
        return REPO+tag+"/"+name;
    }
    static String hex(byte[] bytes){StringBuilder out=new StringBuilder(bytes.length*2);for(byte b:bytes)out.append(String.format(Locale.US,"%02x",b&255));return out.toString();}
    static boolean matches(String expected,byte[] actual){return validDigest(expected)&&MessageDigest.isEqual(expected.toLowerCase(Locale.US).getBytes(java.nio.charset.StandardCharsets.US_ASCII),hex(actual).getBytes(java.nio.charset.StandardCharsets.US_ASCII));}
}
