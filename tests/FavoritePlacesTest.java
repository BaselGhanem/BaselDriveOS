package com.baselghanem.driveos;
import org.json.*;
import java.util.*;
public final class FavoritePlacesTest {
    private static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        String id="0123456789abcdef0123456789abcdef";
        FavoritePlaces p=new FavoritePlaces(id,"النادي","♟","31.95,35.9");
        List<FavoritePlaces> items=Collections.singletonList(p);
        JSONArray stored=FavoritePlaces.json(items,true), outward=FavoritePlaces.json(items,false);
        check(FavoritePlaces.read(stored,true).get(0).address.equals("31.95,35.9"));
        check(!outward.getJSONObject(0).has("address")&&!outward.toString().contains("31.95"));
        check(FavoritePlaces.read(outward,false).get(0).display().contains("النادي"));
        check(FavoritePlaces.read(new JSONArray(),false).isEmpty());
        check(FavoritePlaces.slot(FavoritePlaces.command(id)).equals(id));
        check(FavoritePlaces.command("home").equals("NAV_HOME")&&FavoritePlaces.slot("NAV_WORK").equals("work"));
        check(FavoritePlaces.slot("NAV_FAV:"+id+"42")==null&&FavoritePlaces.command("other")==null);
        JSONObject snapshot=new JSONObject().put("hasHome",true).put("favorites",outward);
        check(FavoritePlaces.available(snapshot,id)&&FavoritePlaces.available(snapshot,"home")&&!FavoritePlaces.available(snapshot,"work"));
        check(!FavoritePlaces.available(new JSONObject(),id));
        JSONArray many=new JSONArray();for(int i=0;i<8;i++)many.put(new JSONObject().put("id",String.format(Locale.ROOT,"%032x",i)).put("name","مكان "+i));
        check(FavoritePlaces.read(many,false).size()==5);
        check(FavoritePlaces.read(new JSONArray().put(outward.get(0)).put(outward.get(0)),false).size()==1);
        System.out.println("Favorite place round trip, privacy, limit, saved-only visibility and backward compatible commands passed");
    }
}
