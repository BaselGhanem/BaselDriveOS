package com.baselghanem.driveos;
public final class CarLinkGateTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(CarLinkGate.screen(false,false,false)==CarLinkGate.Screen.LINK_POPUP);
        check(CarLinkGate.screen(false,true,false)==CarLinkGate.Screen.SETTINGS);
        check(CarLinkGate.screen(true,false,false)==CarLinkGate.Screen.DASHBOARD);
        check(CarLinkGate.screen(true,true,false)==CarLinkGate.Screen.SETTINGS);
        check(CarLinkGate.screen(false,false,true)==CarLinkGate.Screen.PIP);
        check(!CarLinkGate.permitsDashboard(false,false,false));
        check(!CarLinkGate.permitsDashboard(true,true,false));
        check(!CarLinkGate.permitsDashboard(true,false,true));
        check(CarLinkGate.permitsDashboard(true,false,false));
        System.out.println("CarLinkGateTest passed");
    }
}
