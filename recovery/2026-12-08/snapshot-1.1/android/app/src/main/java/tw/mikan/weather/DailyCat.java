package tw.mikan.weather;

import android.content.Context;
import android.content.res.TypedArray;
import android.widget.RemoteViews;
import java.time.LocalDate;

final class DailyCat {
    static final String[] NAMES={"草原小橘","咖啡師豆豆","星帽巫師","雨衣阿晴","海風水手","櫻花糰子","蜜蜂小虎"};
    static final int[] PORTRAITS={R.drawable.portrait_scout,R.drawable.portrait_barista,
            R.drawable.portrait_wizard,R.drawable.portrait_raincoat,R.drawable.portrait_sailor,
            R.drawable.portrait_sakura,R.drawable.portrait_bee};
    private static final int[] TRACKS={R.array.roam_scout,R.array.roam_barista,R.array.roam_wizard,
            R.array.roam_raincoat,R.array.roam_sailor,R.array.roam_sakura,R.array.roam_bee};
    private static final int[] FRAMES={
            R.id.pose_00,R.id.pose_01,R.id.pose_02,R.id.pose_03,R.id.pose_04,R.id.pose_05,
            R.id.pose_06,R.id.pose_07,R.id.pose_08,R.id.pose_09,R.id.pose_10,R.id.pose_11,
            R.id.pose_12,R.id.pose_13,R.id.pose_14,R.id.pose_15,R.id.pose_16,R.id.pose_17,
            R.id.pose_18,R.id.pose_19,R.id.pose_20,R.id.pose_21,R.id.pose_22,R.id.pose_23,
            R.id.pose_24,R.id.pose_25,R.id.pose_26,R.id.pose_27,R.id.pose_28,R.id.pose_29,
            R.id.pose_30,R.id.pose_31,R.id.pose_32,R.id.pose_33};
    static int index(LocalDate date){return date.getDayOfWeek().getValue()-1;}

    static void bind(Context context,RemoteViews views,int index,boolean pet){
        TypedArray track=context.getResources().obtainTypedArray(TRACKS[index]);
        try{
            for(int i=0;i<FRAMES.length;i++)views.setImageViewResource(FRAMES[i],track.getResourceId(i,0));
        }finally{track.recycle();}
        // Start with a clearly visible cat in the middle, or its paw-up pose after a tap.
        views.setDisplayedChild(R.id.cat,pet?13:6);
        views.setContentDescription(R.id.cat,"摸摸"+NAMES[index]);
    }
}
