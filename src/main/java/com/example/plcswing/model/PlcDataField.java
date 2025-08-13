package com.example.plcswing.model;
public class PlcDataField {
    public String area;  // M, Q, I, DB
    public int offset;
    public String type;
    public int bitIndex;
    public int dbNumber;

    public PlcDataField(String area, int offset, String type, int bitIndex, int dbNumber) {
        this.area = area;
        this.offset = offset;
        this.type = type;
        this.bitIndex = bitIndex;
        this.dbNumber = dbNumber;
    }

    public int length() {
        return switch (type.toUpperCase()) {
            case "BOOL", "BYTE", "SINT" -> 1;
            case "INT" -> 2;
            case "DINT", "REAL" -> 4;
            case "LREAL" -> 8;
            default -> 0;
        };
    }
}





//
//public class PlcDataField {
//    public int offset;
//    public String type;
//    public int bitIndex = -1;
//
//    public PlcDataField() {} 
//
//    public PlcDataField(int offset, String type) {
//        this.offset = offset;
//        this.type = type;
//    }
//
//    public PlcDataField(int offset, String type, int bitIndex) {
//        this.offset = offset;
//        this.type = type;
//        this.bitIndex = bitIndex;
//    }
//
//    public int length() {
//        return switch (type.toUpperCase()) {
//            case "INT" -> 2;
//            case "DINT", "REAL" -> 4;
//            case "LREAL" -> 8;
//            case "SINT", "BYTE", "BOOL" -> 1;
//            default -> 0;
//        };
//    }
//}
//
//
//
//














//package com.example.plcswing;
//public class PlcDataField {
//    public int offset;
//    public String type;
//    public int bitIndex = -1;
//
//    public PlcDataField() {} 
//
//    public PlcDataField(int offset, String type) {
//        this.offset = offset;
//        this.type = type;
//    }
//
//    public PlcDataField(int offset, String type, int bitIndex) {
//        this.offset = offset;
//        this.type = type;
//        this.bitIndex = bitIndex;
//    }
//
//    public int length() {
//        return switch (type.toUpperCase()) {
//            case "INT" -> 2;
//            case "DINT", "REAL" -> 4;
//            case "LREAL" -> 8;
//            case "SINT", "BYTE", "BOOL" -> 1;
//            default -> 0;
//        };
//    }
//}
//
