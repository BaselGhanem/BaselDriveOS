package com.baselghanem.driveos;

/** Scope the pairing gate to Drive OS, never to the head unit or Android system UI. */
final class CarLinkGate {
    enum Screen { DASHBOARD, LINK_POPUP, SETTINGS, PIP }
    private CarLinkGate(){}
    static Screen screen(boolean linked, boolean settings, boolean pip) {
        if(pip)return Screen.PIP;
        if(settings)return Screen.SETTINGS;
        return linked?Screen.DASHBOARD:Screen.LINK_POPUP;
    }
    static boolean permitsDashboard(boolean linked, boolean settings, boolean pip) {
        return screen(linked,settings,pip)==Screen.DASHBOARD;
    }
}
