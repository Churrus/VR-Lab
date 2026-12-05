package br.com.vrlab;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
public final class UpdateRulesTest {
    public static void main(String[] args)throws Exception{
        assert UpdateRules.validTag("v0.2.1"); assert !UpdateRules.validTag("v0.2.1/../../x"); assert !UpdateRules.validTag("v0.2.1-beta");
        assert UpdateRules.newer(4,3); assert !UpdateRules.newer(3,3); assert !UpdateRules.newer(2,3);
        assert UpdateRules.validSize(1); assert !UpdateRules.validSize(0); assert !UpdateRules.validSize(UpdateRules.LIMIT+1);
        byte[] d=MessageDigest.getInstance("SHA-256").digest("abc".getBytes(StandardCharsets.UTF_8));
        assert UpdateRules.matches("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",d);
        assert !UpdateRules.matches("0".repeat(64),d); assert !UpdateRules.matches("x",d);
        assert UpdateRules.url("v0.2.1","VR-Lab.apk").equals("https://github.com/Churrus/VR-Lab/releases/download/v0.2.1/VR-Lab.apk");
        try{UpdateRules.url("v0.2.1","../x");throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println("UpdateRules: 14 checks passed");
    }
}
