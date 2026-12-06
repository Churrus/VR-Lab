package br.com.vrlab;
public final class GamingMenuTest {
    private static int n;
    private static void check(boolean v){if(!v)throw new AssertionError("case "+(n+1));n++;}
    public static void main(String[] args){
        GameRules.MenuGuard g=new GameRules.MenuGuard();
        g.transition(1000);
        check(!g.ready(1499));check(g.ready(1500));
        // Holding the same pinch after pressing JOGAR never reopens the menu.
        for(long t=1000;t<5000;t+=16)check(!g.twoHandOpen(true,true,true,false,t));
        // Losing the hands or moving a closed pinch out of the upper area is not a release.
        check(!g.twoHandOpen(true,false,false,false,5000));
        check(!g.twoHandOpen(true,true,false,false,5050));
        for(long t=5100;t<7000;t+=20)check(!g.twoHandOpen(true,true,true,false,t));
        // Only after a visible release can a new two-hand hold open the menu.
        check(!g.twoHandOpen(true,true,false,true,7000));
        check(!g.twoHandOpen(true,true,true,false,7100));
        check(!g.twoHandOpen(true,true,true,false,7899));
        check(g.twoHandOpen(true,true,true,false,7900));
        for(long t=7900;t<10000;t+=20)check(!g.twoHandOpen(false,true,true,false,t));
        // The menu is closed with JOGAR, never by an ongoing two-hand hold.
        g.transition(10000);
        check(!g.twoHandOpen(true,true,false,true,10010));
        check(!g.twoHandOpen(true,true,true,false,10500));
        check(!g.twoHandOpen(true,false,false,false,11000));
        check(!g.twoHandOpen(true,true,true,false,11010));
        check(!g.twoHandOpen(true,true,true,false,11809));
        check(g.twoHandOpen(true,true,true,false,11810));
        GameRules.InputFault f=new GameRules.InputFault();
        for(String status:new String[]{"OK","Aguardando comandos","",null}){check(!f.observe(status));check(!f.blocked());}
        check(f.observe("Input VR: IllegalStateException"));check(f.blocked());
        for(String status:new String[]{"OK","Aguardando comandos","Mouse recusado"}){check(!f.observe(status));check(f.blocked());check(f.reason().equals("Input VR: IllegalStateException"));}
        f.reset();check(!f.blocked());check(f.reason().isEmpty());check(f.observe("Tela inválida"));
        System.out.println("GamingMenu OK: "+n+" verificações");
    }
}
