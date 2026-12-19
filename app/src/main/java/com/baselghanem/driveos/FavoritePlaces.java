package com.baselghanem.driveos;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

final class FavoritePlaces {
    static final int LIMIT=5;
    private static final String[] ICONS={"★","●","✚","▰","◆","♟","☕","✈"};
    static final String[] ICON_NAMES={"★ مفضلة","● موقع","✚ صحة","▰ تسوق","◆ زيارة","♟ نادي","☕ قهوة","✈ سفر"};
    final String id,name,icon,address;
    FavoritePlaces(String id,String name,String icon,String address){
        this.id=id;this.name=name;this.icon=icon;this.address=address;
    }
    static String name(String s){return s==null?"":s.replaceAll("[\\p{C}]","").trim().replaceAll("\\s+"," ");}
    static int iconIndex(String s){for(int i=0;i<ICONS.length;i++)if(ICONS[i].equals(s))return i;return 0;}
    static String icon(int index){return ICONS[Math.max(0,Math.min(ICONS.length-1,index))];}
    static boolean validId(String id){return id!=null&&id.matches("[0-9a-f]{32}");}
    static String command(String slot){
        if("home".equals(slot))return "NAV_HOME";
        if("work".equals(slot))return "NAV_WORK";
        return validId(slot)?"NAV_FAV:"+slot:null;
    }
    static String slot(String command){
        if("NAV_HOME".equals(command))return "home";
        if("NAV_WORK".equals(command))return "work";
        if(command!=null&&command.startsWith("NAV_FAV:")&&validId(command.substring(8)))return command.substring(8);
        return null;
    }
    static boolean available(JSONObject data,String slot){
        if("home".equals(slot))return data.optBoolean("hasHome");
        if("work".equals(slot))return data.optBoolean("hasWork");
        return find(read(data.optJSONArray("favorites"),false),slot)!=null;
    }
    static List<FavoritePlaces> read(JSONArray data,boolean includeAddress){
        List<FavoritePlaces> items=new ArrayList<>();
        for(int i=0;data!=null&&i<Math.min(data.length(),LIMIT);i++){
            JSONObject item=data.optJSONObject(i);
            if(item==null)continue;
            String id=item.optString("id"),n=name(item.optString("name"));
            String address=includeAddress?DestinationText.parse(item.optString("address")):"";
            if(!validId(id)||n.isEmpty()||n.length()>32||find(items,id)!=null||(includeAddress&&address.isEmpty()))continue;
            items.add(new FavoritePlaces(id,n,icon(iconIndex(item.optString("icon"))),address));
        }
        return items;
    }
    static FavoritePlaces find(List<FavoritePlaces> items,String id){
        if(validId(id))for(FavoritePlaces item:items)if(item.id.equals(id))return item;
        return null;
    }
    static JSONArray json(List<FavoritePlaces> items,boolean includeAddress){
        JSONArray data=new JSONArray();
        for(FavoritePlaces item:items)try{
            JSONObject o=new JSONObject().put("id",item.id).put("name",item.name).put("icon",item.icon);
            if(includeAddress)o.put("address",item.address);
            data.put(o);
        }catch(org.json.JSONException ignored){}
        return data;
    }
    String display(){return icon+"  "+name;}
}
