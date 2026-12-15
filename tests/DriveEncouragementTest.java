package com.baselghanem.driveos;
public final class DriveEncouragementTest {
    public static void main(String[] args){
        if(!DriveEncouragement.isNight(5)||DriveEncouragement.isNight(6)
                ||DriveEncouragement.isNight(17)||!DriveEncouragement.isNight(18))throw new AssertionError("local day/night");
        String first=DriveEncouragement.message(100,14,0,0);
        if(!first.equals(DriveEncouragement.message(100,14,0,44)))throw new AssertionError("slot stability");
        if(first.equals(DriveEncouragement.message(100,14,0,45)))throw new AssertionError("45 second rotation");
        if(first.equals(DriveEncouragement.message(100,20,0,0)))throw new AssertionError("night distinct");
        if(first.equals(DriveEncouragement.message(101,14,0,0)))throw new AssertionError("next day rotation");
    }
}
