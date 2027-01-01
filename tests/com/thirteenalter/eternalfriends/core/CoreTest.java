package com.thirteenalter.eternalfriends.core;
import java.util.Random;
public final class CoreTest {
    private static long checks;
    static void check(boolean value,String id){checks++;if(!value)throw new AssertionError(id);}
    static void suite(String name,Runnable r){long start=checks;r.run();System.out.println("PASS "+name+" ("+(checks-start)+" assertions)");}
    public static void main(String[] args){
        suite("P01 all 200 levels, stats, XP thresholds and 20 unlock thresholds",()->{
            for(int l=1;l<=200;l++){
                var p=new Progression(l,0);check(p.level()==l,"level "+l);check(p.xp()==0,"initial xp "+l);
                check(Progression.health(l)==40+2*(l-1),"health "+l);check(Progression.mana(l)==100+5*(l-1),"mana "+l);
                check(Progression.attack(l)==6+.5*(l-1),"attack "+l);check(Progression.defense(l)==6+.5*(l-1),"defense "+l);
                check(Progression.efficiency(l)==100+.75*(l-1),"efficiency "+l);check(Progression.reduction(l)>=0&&Progression.reduction(l)<=.65,"reduction "+l);
                int expectedRank=l<20?0:l<50?1:l<100?2:l<150?3:l<200?4:5;check(Progression.rank(l)==expectedRank,"rank "+l);
                check(Progression.milestones(l)==l/10,"unlock count "+l);
                if(l<200){int req=100+25*(l-1);check(Progression.required(l)==req,"req "+l);check(p.award(req-1)==0,"pre threshold "+l);check(p.xp()==req-1,"xp "+l);check(p.award(1)==1&&p.level()==l+1&&p.xp()==0,"exact threshold "+l);}
                else check(Progression.required(l)==0&&p.award(Integer.MAX_VALUE)==0&&p.xp()==0,"max level");
            }
        });
        suite("P02 bounds, malformed saves, overflow and multi-level",()->{
            var p=new Progression(Integer.MIN_VALUE,Integer.MIN_VALUE);check(p.level()==1&&p.xp()==0,"min save");
            p=new Progression(Integer.MAX_VALUE,Integer.MAX_VALUE);check(p.level()==200&&p.xp()==0,"max save");
            p=new Progression(1,Integer.MAX_VALUE);check(p.xp()==99,"xp sanitize");check(p.award(0)==0&&p.xp()==99,"zero");check(p.award(Integer.MIN_VALUE)==0&&p.xp()==99,"negative");check(p.award(Integer.MAX_VALUE)==199&&p.level()==200&&p.xp()==0,"overflow");
            p=new Progression(1,0);check(p.award(225)==2&&p.level()==3&&p.xp()==0,"two exact");
            p=new Progression(199,0);check(p.award(100000)==1&&p.level()==200&&p.xp()==0,"cap crossing");
        });
        suite("P03 seeded randomized independent cumulative XP oracle and restore",()->{
            long[] thresholds=new long[201];for(int l=2;l<=200;l++)thresholds[l]=thresholds[l-1]+100+25L*(l-2);
            var random=new Random(2419);for(int run=0;run<120;run++){
                var p=new Progression(1,0);long total=0;
                for(int i=0;i<300;i++){int value=random.nextInt(6000)-100;int before=p.level();int gained=p.award(value);total=Math.min(thresholds[200],total+Math.max(0,value));int expected=1;while(expected<200&&thresholds[expected+1]<=total)expected++;check(p.level()==expected,"oracle level");check(p.xp()==(expected==200?0:total-thresholds[expected]),"oracle xp");check(gained==expected-before,"delta");p=new Progression(p.level(),p.xp());}
            }
        });
        suite("R01 recovery boundaries, pause, restore and one event per cycle",()->{
            for(int duration:new int[]{1,600,900,1200,72000}){var r=new Recovery(0,duration,0);check(!r.downed(),"initial");check(r.collapse(duration),"collapse");check(!r.collapse(duration)&&r.cycle()==1,"no double collapse");for(int i=0;i<100;i++)check(!r.tick(false)&&r.remaining()==duration,"pause");
                for(int tick=1;tick<=duration;tick++){if(tick==duration/2)r=new Recovery(r.remaining(),r.duration(),r.cycle());check(r.tick(true)==(tick==duration),"recover event "+duration+":"+tick);check(r.remaining()==duration-tick,"timer");check(r.fraction()>=0&&r.fraction()<=1,"fraction");}
                check(!r.downed()&&!r.tick(true)&&r.fraction()==1,"no repeat");check(r.collapse(duration)&&r.cycle()==2,"second cycle");}
        });
        suite("R02 malformed recovery saves and edge durations",()->{
            var r=new Recovery(Integer.MAX_VALUE,0,Long.MIN_VALUE);check(r.remaining()==1&&r.duration()==1&&r.cycle()==0,"sanitize");check(r.tick(true),"recovered");check(r.collapse(Integer.MIN_VALUE)&&r.duration()==1,"min duration");
            r=new Recovery(-1,Integer.MAX_VALUE,Long.MAX_VALUE);check(r.remaining()==0&&r.duration()==72000,"max duration");check(r.collapse(72000)&&r.cycle()==Long.MAX_VALUE,"cycle saturates");
        });
        suite("S01 finite pulse and exact distress thresholds",()->{
            check(Recovery.pulse(0,40)==0,"no loss");check(Recovery.pulse(2,40)<Recovery.pulse(15,40),"intensity");check(Recovery.pulse(100,40)==1,"cap");check(Recovery.pulse(-1,40)==0,"negative");check(Recovery.pulse(1,0)==0,"max zero");check(Recovery.pulse(Float.NaN,40)==0,"nan");check(Recovery.pulse(1,Float.POSITIVE_INFINITY)==0,"infinity");
            check(Recovery.distress(.5f)==0,"50 exact");check(Recovery.distress(Math.nextDown(.5f))==1,"50 below");check(Recovery.distress(.25f)==1,"25 exact");check(Recovery.distress(Math.nextDown(.25f))==2,"25 below");check(Recovery.distress(.1f)==2,"10 exact");check(Recovery.distress(Math.nextDown(.1f))==3,"10 below");check(Recovery.distress(Float.NaN)==0,"nonfinite");
        });
        suite("B01 owner credentials, rotation, uniqueness and restore",()->{
            var a=java.util.UUID.randomUUID();var b=java.util.UUID.randomUUID();var c=java.util.UUID.randomUUID();var d=java.util.UUID.randomUUID();var t=java.util.UUID.randomUUID();var u=java.util.UUID.randomUUID();var v=java.util.UUID.randomUUID();var ledger=new BondLedger();
            check(!ledger.authorized(a,t)&&!ledger.authorized(null,null),"no credentials");check(!ledger.bind(a,c),"unregistered");ledger.issue(a,t);ledger.issue(b,u);check(ledger.authorized(a,t)&&!ledger.authorized(b,t)&&!ledger.authorized(a,u),"owner isolation");check(ledger.bind(a,c),"first bond");check(!ledger.bind(a,d)&&!ledger.bind(b,c),"one-to-one");check(ledger.bind(b,d),"second owner");ledger.issue(a,v);check(!ledger.authorized(a,t)&&ledger.authorized(a,v)&&ledger.companion(a).equals(c),"rotation preserves bond");check(ledger.authorized(b,u),"other credential unchanged");
            var restored=new BondLedger();ledger.credentials().forEach(restored::issue);ledger.bonds().forEach((owner,companion)->check(restored.bind(owner,companion),"restore bind"));check(restored.authorized(a,v)&&restored.companion(a).equals(c)&&!restored.bind(a,d),"restore");
            try{ledger.bonds().clear();throw new AssertionError("mutable export");}catch(UnsupportedOperationException expected){check(true,"immutable export");}
        });
        System.out.println("TOTAL PASS: "+checks+" assertions across 7 suites. Pure Java only; no Minecraft integration executed.");
    }
}
