package com.baselghanem.driveos;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Arrays;

public final class PairQrGridTest {
    public static void main(String[] args)throws Exception{
        String payload="192.168.123.251:"+String.format("%064x",42)+":"+String.format("%032x",55);
        BitMatrix m=PairQrGrid.encode(payload);
        if(m.getWidth()!=m.getHeight()||m.getEnclosingRectangle()[0]!=4||m.getEnclosingRectangle()[1]!=4)
            throw new AssertionError("square with standard quiet zone");
        for(int side:new int[]{180,224,329,481}){
            int scale=PairQrGrid.modulePixels(side,m.getWidth());
            if(scale<3)throw new AssertionError("insufficient QR pixels");
            int extra=(side-scale*m.getWidth())/2;
            int[] pixels=new int[side*side];
            Arrays.fill(pixels,0xffffffff);
            for(int y=0;y<m.getHeight();y++)
                for(int x=0;x<m.getWidth();x++)
                    if(m.get(x,y))for(int j=0;j<scale;j++)for(int i=0;i<scale;i++)
                        pixels[(extra+y*scale+j)*side+extra+x*scale+i]=0xff000000;
            String result=new QRCodeReader().decode(new BinaryBitmap(
                new HybridBinarizer(new RGBLuminanceSource(side,side,pixels)))).getText();
            if(!payload.equals(result))throw new AssertionError("scan mismatch");
        }
    }
}
