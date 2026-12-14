package com.baselghanem.driveos;

public final class SupportedAppsTest {
    public static void main(String[] args){
        SupportedApps apps=new SupportedApps();
        boolean[] installed={false};
        int[] launched={0};
        apps.add("Built-in",()->true,()->launched[0]++);
        apps.add("Known installed integration",()->installed[0],()->launched[0]++);
        apps.add("Failed availability",()->{throw new IllegalStateException();},()->{throw new AssertionError();});
        if(apps.available().size()!=1)throw new AssertionError("Unavailable integration was shown");
        installed[0]=true;
        if(apps.available().size()!=2)throw new AssertionError("Newly available integration was not shown");
        apps.add("New supported app",()->true,()->launched[0]++);
        if(apps.available().size()!=3)throw new AssertionError("New integration absent");
        apps.available().get(1).launch.run();
        if(launched[0]!=1)throw new AssertionError("Wrong launch");
        try{apps.add("Missing action",()->true,null);throw new AssertionError("Added unlaunchable app");}
        catch(IllegalArgumentException expected){}
        System.out.println("PASS: available registered integrations only, refresh, launch and fail closed");
    }
}
