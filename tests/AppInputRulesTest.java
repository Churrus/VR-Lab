package br.com.vrlab;
public final class AppInputRulesTest {
    public static void main(String[] args){
        int cases=0;
        for(int bits=0;bits<16;bits++){
            boolean ready=(bits&1)!=0,visible=(bits&2)!=0,focused=(bits&4)!=0,external=(bits&8)!=0;
            boolean expected=bits==7||bits==11||bits==15;
            if(AppInputRules.allowGestures(ready,visible,focused,external)!=expected)throw new AssertionError(bits);
            cases++;
        }
        // Repeated clicks still permitted after focus moves to the virtual screen.
        for(int n=0;n<100;n++){
            if(!AppInputRules.allowGestures(true,true,n==0,true))throw new AssertionError(n);
            cases++;
        }
        for(int dx=-30;dx<=30;dx++)for(int dy=-30;dy<=30;dy++){
            boolean expected=Math.hypot(dx,dy)>=24;
            if(AppInputRules.isDrag(400,190,400+dx,190+dy)!=expected)throw new AssertionError(dx+","+dy);
            cases++;
        }
        System.out.println("AppInputRules OK: "+cases+" casos");
    }
}
