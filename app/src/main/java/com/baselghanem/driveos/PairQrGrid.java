package com.baselghanem.driveos;

import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.util.EnumMap;

/** Four quiet modules plus integer scaling so the camera sees crisp module edges. */
final class PairQrGrid {
    static BitMatrix encode(String code)throws WriterException{
        EnumMap<EncodeHintType,Object> options=new EnumMap<>(EncodeHintType.class);
        options.put(EncodeHintType.MARGIN,4);
        options.put(EncodeHintType.ERROR_CORRECTION,ErrorCorrectionLevel.M);
        return new QRCodeWriter().encode(code,BarcodeFormat.QR_CODE,1,1,options);
    }
    static int modulePixels(int side,int modules){return Math.max(0,side/modules);}
}
