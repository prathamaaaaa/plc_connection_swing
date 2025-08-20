
package com.example.plcswing.controller;

import com.example.plcswing.database.DatabaseManager;

import com.example.plcswing.model.PlcDataField;
import com.example.plcswing.ui.PlcMonitorUI;
import com.github.s7connector.api.DaveArea;
import com.github.s7connector.api.S7Connector;
import com.github.s7connector.api.factory.S7ConnectorFactory;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class PlcReader {
	private JComboBox<String> writeAreaComboBox;
	private JTextField writeDbNumberField;

	private static final boolean USE_SIMULATION = false;
	private volatile boolean running = false;
	private final DatabaseManager dbManager = new DatabaseManager();

	private List<PlcDataField> fieldMap = new ArrayList<>();

	private byte[] simulateData(PlcDataField field) {
		int length = field.length();
		byte[] data = new byte[length];

		switch (field.type.toUpperCase()) {
		case "INT":
			ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN).putShort((short) 1234);
			break;
		case "DINT":
			ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN).putInt(56789);
			break;
		case "REAL":
			ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN).putFloat(3.14f);
			break;
		case "LREAL":
			ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN).putDouble(123.456);
			break;
		case "BOOL":
			// Set a pattern where bit at bitIndex is set
			data[0] = 0;
			if (field.bitIndex >= 0 && field.bitIndex < 8) {
				data[0] = (byte) (1 << field.bitIndex);
			}
			break;
		case "BYTE":
		case "SINT":
			data[0] = (byte) 0xAB;
			break;
		default:
			// Leave zeros for unsupported or unknown types
			break;
		}

		return data;
	}

	public PlcReader() {
		loadFieldsFromCSV("plc_mapping.csv");
	}

//    private void loadFieldsFromCSV(String filePath) {
//        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
//            String line;
//            while ((line = reader.readLine()) != null) {
//                if (line.trim().isEmpty() || line.startsWith("#")) continue;
//                String[] parts = line.split(",");
//                if (parts[0].equalsIgnoreCase("Offset")) continue; // Skip header
//                int offset = Integer.parseInt(parts[0].trim());
//                String type = parts[1].trim();
//                int bitIndex = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : -1;
//                fieldMap.add(new PlcDataField(offset, type, bitIndex));
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//            System.err.println("Failed to load CSV: " + e.getMessage());
//        }
//    }
	private void loadFieldsFromCSV(String filePath) {
	    try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
	        String line;
	        boolean firstLine = true;
	        while ((line = reader.readLine()) != null) {
	            if (firstLine) {firstLine = false; continue;} // Skip header
	            if (line.trim().isEmpty()) continue;
	            String[] parts = line.split(",");
	            if (parts.length < 3) continue;
	            String name = parts[0].trim();
	            String address = parts[1].trim();
	            String type = parts[2].trim();
	            PlcDataField field = parseAddressToPlcDataField(address, type);
	            if (field != null) fieldMap.add(field);
	        }
	    } catch (Exception e) {
	        e.printStackTrace();
	        System.err.println("Failed to load CSV: " + e.getMessage());
	    }
	}
	private PlcDataField parseAddressToPlcDataField(String address, String type) {
	    address = address.toUpperCase();
	    try {
	        if (address.startsWith("I") || address.startsWith("M") || address.startsWith("Q")) {
	            String area = address.substring(0, 1);
	            if(address.length() > 2 && address.charAt(1) == 'W') {
	                int offset = Integer.parseInt(address.substring(2));
	                return new PlcDataField(area, offset, type, -1, 0);
	            } else if(address.length() > 2 && address.charAt(1) == 'D') { 
	                int offset = Integer.parseInt(address.substring(2));
	                return new PlcDataField(area, offset, type, -1, 0);
	            } else if(address.length() > 2 && address.charAt(1) == 'B') { 
	                int offset = Integer.parseInt(address.substring(2));
	                return new PlcDataField(area, offset, type, -1, 0);
	            } else if(address.contains(".")) { 
	                String[] split = address.substring(1).split("\\.");
	                int byteOffset = Integer.parseInt(split[0]);
	                int bitIndex = Integer.parseInt(split[1]);
	                return new PlcDataField(area, byteOffset, type, bitIndex, 0);
	            } else if(address.length()>1) { 
	                int offset = Integer.parseInt(address.substring(1));
	                return new PlcDataField(area, offset, type, -1, 0);
	            }
	        }
	        else if (address.startsWith("DB")) {
	            String dbInfo = address.substring(2);
	            int dbNumEndIdx = dbInfo.indexOf(".");
	            int dbNumber = Integer.parseInt(dbInfo.substring(0, dbNumEndIdx));
	            String rest = dbInfo.substring(dbNumEndIdx+1);
	            if (rest.startsWith("DBX")) { // Bit in DB
	                String bitAddr = rest.substring(3); // e.g. "0.0"
	                String[] split = bitAddr.split("\\.");
	                int byteOffset = Integer.parseInt(split[0]);
	                int bitIndex = Integer.parseInt(split[1]);
	                return new PlcDataField("DB", byteOffset, type, bitIndex, dbNumber);
	            } else if (rest.startsWith("DBW")) { // Word in DB
	                int offset = Integer.parseInt(rest.substring(3));
	                return new PlcDataField("DB", offset, type, -1, dbNumber);
	            } else if (rest.startsWith("DBD")) { // DINT/REAL in DB
	                int offset = Integer.parseInt(rest.substring(3));
	                return new PlcDataField("DB", offset, type, -1, dbNumber);
	            } else if (rest.startsWith("DBB")) { // Byte in DB
	                int offset = Integer.parseInt(rest.substring(3));
	                return new PlcDataField("DB", offset, type, -1, dbNumber);
	            }
	        }
	    } catch (Exception e) {
	        System.err.println("Could not parse address: "+address);
	    }
	    return null;
	}

	private DaveArea mapArea(String areaStr) {
		return switch (areaStr.toUpperCase()) {
		case "M" -> DaveArea.FLAGS;
		case "Q" -> DaveArea.OUTPUTS;
		case "I" -> DaveArea.INPUTS;
		case "DB" -> DaveArea.DB;
		default -> throw new IllegalArgumentException("Unknown area: " + areaStr);
		};
	}

	public void startContinuousRead(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui,
			int intervalMillis) {
		if (running)
			return;
		running = true;

		Thread t = new Thread(() -> {
			while (running) {
				readOnce(ip, rack, slot, db, start, ui);
				try {
					Thread.sleep(intervalMillis);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		});

		t.setDaemon(true);
		t.start();
	}

	public void stopReading() {
		running = false;
	}

	public void readOnce(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
		try (S7Connector connector = USE_SIMULATION ? null
				: S7ConnectorFactory.buildTCPConnector().withHost(ip).withRack(rack).withSlot(slot).build()) {

			StringBuilder output = new StringBuilder("Parsed values:\n");

			for (PlcDataField field : fieldMap) {
				try {
					DaveArea area = mapArea(field.area);
					int dbNumber = (area == DaveArea.DB) ? field.dbNumber : 0;
					byte[] raw = USE_SIMULATION ? simulateData(field)
							: connector.read(area, dbNumber, field.length(), field.offset);

					String valueStr = switch (field.type.toUpperCase()) {
					case "INT" -> Short.toString(ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).getShort());
					case "DINT" -> Integer.toString(ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).getInt());
					case "REAL" -> Float.toString(ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).getFloat());
					case "LREAL" -> Double.toString(ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN).getDouble());
					case "SINT", "BYTE" -> Integer.toString(raw[0] & 0xFF);
					case "BOOL" -> {
						int mask = 1 << field.bitIndex;
						boolean bit = (raw[0] & mask) != 0;
						yield Boolean.toString(bit);
					}
					default -> "Unsupported";
					};

					output.append(field.area).append(field.area.equalsIgnoreCase("DB") ? field.dbNumber : "")
							.append(" Offset ").append(field.offset).append(" [").append(field.type).append("]")
							.append((field.bitIndex >= 0) ? " Bit " + field.bitIndex : "").append(": ").append(valueStr)
							.append("\n");

					dbManager.insertParsedValue(ip, field.offset, field.type, valueStr, field.bitIndex);

				} catch (Exception e) {
					output.append("Error reading ").append(field.area).append(" offset ").append(field.offset)
							.append(": ").append(e.getMessage()).append("\n");
				}
			}

			ui.updateStatus(output.toString());
			System.out.println(output);

		} catch (Exception e) {
			ui.updateStatus("Error: " + e.getMessage());
			e.printStackTrace();
		}
	}

	public void writeToPlc(String ip, int rack, int slot, String areaStr,
            int offset, String type, Object value,
            Integer bitIndex, Integer dbNum)
	{
		try (S7Connector connector = S7ConnectorFactory.buildTCPConnector().withHost(ip).withRack(rack).withSlot(slot)
				.build()) {

			DaveArea area = mapArea(areaStr);
			int targetDb = (area == DaveArea.DB) ? dbNum : 0;

			byte[] writeBuffer;
			switch (type.toUpperCase()) {
			case "INT" -> writeBuffer = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN)
					.putShort((short) Integer.parseInt(value.toString())).array();
			case "DINT" -> writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN)
					.putInt(Integer.parseInt(value.toString())).array();
			case "REAL" -> writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN)
					.putFloat(Float.parseFloat(value.toString())).array();
			case "LREAL" -> writeBuffer = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN)
					.putDouble(Double.parseDouble(value.toString())).array();
			case "SINT", "BYTE" -> writeBuffer = new byte[] { (byte) Integer.parseInt(value.toString()) };
			case "BOOL" -> {
				byte[] original = connector.read(area, targetDb, 1, offset);
				byte b = original[0];
				int mask = 1 << bitIndex;
				boolean boolVal = Boolean.parseBoolean(value.toString());
				if (boolVal)
					b |= mask;
				else
					b &= ~mask;
				writeBuffer = new byte[] { b };
			}
			default -> throw new IllegalArgumentException("Unsupported type: " + type);
			}

			connector.write(area, targetDb, offset, writeBuffer);
			System.out.println("Write successful to " + areaStr + " offset " + offset + " value: " + value);

		} catch (Exception e) {
			System.err.println("Error writing to PLC: " + e.getMessage());
			e.printStackTrace();
		}
	}

}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
//    public void readOnce(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//
//        try (S7Connector connector = USE_SIMULATION ? null :
//                S7ConnectorFactory.buildTCPConnector()
//                        .withHost(ip)
//                        .withRack(rack)
//                        .withSlot(slot)
//                        .build()) {
//
//            int totalBytes = fieldMap.stream().mapToInt(f -> f.offset + f.length()).max().orElse(32);
////            byte[] data = USE_SIMULATION ? new byte[totalBytes] :
////                    connector.read(DaveArea.DB, db, totalBytes, start);
//
//            byte[] data;
//            if (USE_SIMULATION) {
//                data = new byte[totalBytes];
//
//                ByteBuffer.wrap(data, 0, 2).order(ByteOrder.BIG_ENDIAN).putShort((short) 1234); 
//                ByteBuffer.wrap(data, 2, 4).order(ByteOrder.BIG_ENDIAN).putInt(56789);        
//                ByteBuffer.wrap(data, 6, 4).order(ByteOrder.BIG_ENDIAN).putFloat(3.14f);     
//                data[10] = (byte) 0b00000011;
//                
//                
//            } else {
//                data = connector.read(DaveArea.FLAGS, db, totalBytes, start);
//            }
//
//            StringBuilder output = new StringBuilder("Parsed values:\n");
//
//            for (PlcDataField field : fieldMap) {
//                try {
//                    String valueStr = switch (field.type.toUpperCase()) {
//                        case "INT" -> Short.toString(ByteBuffer.wrap(data, field.offset, 2).order(ByteOrder.BIG_ENDIAN).getShort());
//                        case "DINT" -> Integer.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getInt());
//                        case "REAL" -> Float.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getFloat());
//                        case "LREAL" -> Double.toString(ByteBuffer.wrap(data, field.offset, 8).order(ByteOrder.BIG_ENDIAN).getDouble());
//                        case "SINT", "BYTE" -> Integer.toString(data[field.offset] & 0xFF);
//                        case "BOOL" -> {
//                            int mask = 1 << field.bitIndex;
//                            boolean bit = (data[field.offset] & mask) != 0;
//                            yield Boolean.toString(bit);
//                        }
//                        default -> "Unsupported";
//                    };
//
//                    output.append("Offset ").append(field.offset)
//                          .append(" [").append(field.type).append("]")
//                          .append(field.bitIndex >= 0 ? " Bit " + field.bitIndex : "")
//                          .append(": ").append(valueStr).append("\n");
//
//                    dbManager.insertParsedValue(ip, field.offset, field.type, valueStr, field.bitIndex);
//
//                } catch (Exception e) {
//                    output.append("Error reading offset ").append(field.offset).append(": ").append(e.getMessage()).append("\n");
//                }
//            }
//
//            ui.updateStatus(output.toString());
//            System.out.println(output);
//
//        } catch (Exception e) {
//            ui.updateStatus("Error: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }

//    public void writeToPlc(String ip, int rack, int slot, int db, int start, int offset, String type, Object value, Integer bitIndex) {
//        try (S7Connector connector = S7ConnectorFactory.buildTCPConnector()
//                .withHost(ip)
//                .withRack(rack)
//                .withSlot(slot)
//                .build()) {
//
//            byte[] writeBuffer;
//
//            switch (type.toUpperCase()) {
//                case "INT" -> {
//                    writeBuffer = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN).putShort((short) Integer.parseInt(value.toString())).array();
//                }
//                case "DINT" -> {
//                    writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(Integer.parseInt(value.toString())).array();
//                }
//                case "REAL" -> {
//                    writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putFloat(Float.parseFloat(value.toString())).array();
//                }
//                case "LREAL" -> {
//                    writeBuffer = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putDouble(Double.parseDouble(value.toString())).array();
//                }
//                case "SINT", "BYTE" -> {
//                    writeBuffer = new byte[]{(byte) Integer.parseInt(value.toString())};
//                }
//                case "BOOL" -> {
//                    byte[] original = connector.read(DaveArea.DB, db, 1, offset);
//                    byte b = original[0];
//                    int mask = 1 << bitIndex;
//                    boolean boolVal = Boolean.parseBoolean(value.toString());
//                    if (boolVal) {
//                        b |= mask;
//                    } else {
//                        b &= ~mask;
//                    }
//                    writeBuffer = new byte[]{b};
//                }
//                default -> throw new IllegalArgumentException("Unsupported type: " + type);
//            }
//
//            connector.write(DaveArea.FLAGS, db, offset, writeBuffer);
//            System.out.println("Write successful at offset " + offset + " with value: " + value);
//
//        } catch (Exception e) {
//            System.err.println("Error writing to PLC: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }


//package com.example.plcswing;
//
//import com.github.s7connector.api.DaveArea;
//import com.github.s7connector.api.S7Connector;
//import com.github.s7connector.api.factory.S7ConnectorFactory;
//
//import javax.swing.SwingUtilities;
//import java.nio.ByteBuffer;
//import java.nio.ByteOrder;
//import java.util.List;
//
//public class PlcReader {
//
//    private static final boolean USE_SIMULATION = true;
//    private volatile boolean running = false;
//    private final DatabaseManager dbManager = new DatabaseManager();
//
//    private static final List<PlcDataField> fieldMap = List.of(
//        new PlcDataField(0, "INT"),     // a
//        new PlcDataField(2, "INT"),     // b
//        new PlcDataField(4, "INT"),     // c
//        new PlcDataField(6, "INT"),     // d
//        new PlcDataField(8, "INT"),     // d_1
//        new PlcDataField(10, "INT"),    // d_2
//        new PlcDataField(12, "INT"),    // d_3
//        new PlcDataField(14, "INT"),    // d_4
//        new PlcDataField(16, "INT"),    // real_a (int type)
//        new PlcDataField(18, "REAL"),
//        new PlcDataField(22, "DINT"),   // dint_1
//        new PlcDataField(26, "SINT"),   // byte_1
//        new PlcDataField(27, "BOOL", 0),
//        new PlcDataField(27, "BOOL", 1),
//        new PlcDataField(27, "BOOL", 2),
//        new PlcDataField(27, "BOOL", 3),
//        new PlcDataField(27, "BOOL", 4),
//        new PlcDataField(27, "BOOL", 5),
//        new PlcDataField(27, "BOOL", 6),
//        new PlcDataField(27, "BOOL", 7),
//        new PlcDataField(28, "LREAL")   // long_a
//    );
//
//    public void startContinuousRead(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui, int intervalMillis) {
//        if (running) return;
//        running = true;
//
//        Thread t = new Thread(() -> {
//            while (running) {
//                readOnce(ip, rack, slot, db, start, ui);
//                try {
//                    Thread.sleep(intervalMillis);
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                    break;
//                }
//            }
//        });
//
//        t.setDaemon(true);
//        t.start();
//    }
//
//    public void stopReading() {
//        running = false;
//    }
//
//    public void readOnce(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//
//        try (S7Connector connector = USE_SIMULATION ? null :
//                S7ConnectorFactory.buildTCPConnector()
//                        .withHost(ip)
//                        .withRack(rack)
//                        .withSlot(slot)
//                        .build()) {
//
//            int totalBytes = fieldMap.stream().mapToInt(f -> f.offset + f.length()).max().orElse(32);
//            byte[] data = USE_SIMULATION ? new byte[totalBytes] :
//                    connector.read(DaveArea.DB, db, totalBytes, start);
//
//            StringBuilder output = new StringBuilder("Parsed values:\n");
//
//            for (PlcDataField field : fieldMap) {
//                try {
//                    String valueStr = switch (field.type.toUpperCase()) {
//                        case "INT" -> Short.toString(ByteBuffer.wrap(data, field.offset, 2).order(ByteOrder.BIG_ENDIAN).getShort());
//                        case "DINT" -> Integer.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getInt());
//                        case "REAL" -> Float.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getFloat());
//                        case "LREAL" -> Double.toString(ByteBuffer.wrap(data, field.offset, 8).order(ByteOrder.BIG_ENDIAN).getDouble());
//                        case "SINT", "BYTE" -> Integer.toString(data[field.offset] & 0xFF);
//                        case "BOOL" -> {
//                            int mask = 1 << field.bitIndex;
//                            boolean bit = (data[field.offset] & mask) != 0;
//                            yield Boolean.toString(bit);
//                        }
//                        default -> "Unsupported";
//                    };
//
//                    output.append("Offset ").append(field.offset)
//                          .append(" [").append(field.type).append("]")
//                          .append(field.bitIndex >= 0 ? " Bit " + field.bitIndex : "")
//                          .append(": ").append(valueStr).append("\n");
//
//                    dbManager.insertParsedValue(ip, field.offset, field.type, valueStr, field.bitIndex);
//
//                } catch (Exception e) {
//                    output.append("Error reading offset ").append(field.offset).append(": ").append(e.getMessage()).append("\n");
//                }
//            }
//
//            ui.updateStatus(output.toString());
//            System.out.println(output);
//
//        } catch (Exception e) {
//            ui.updateStatus("Error: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//
//
//    public void writeToPlc(String ip, int rack, int slot, int db, int start, int offset, String type, Object value, Integer bitIndex) {
//        try (S7Connector connector = S7ConnectorFactory.buildTCPConnector()
//                .withHost(ip)
//                .withRack(rack)
//                .withSlot(slot)
//                .build()) {
//
//            byte[] writeBuffer;
//
//            switch (type.toUpperCase()) {
//                case "INT" -> {
//                    writeBuffer = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN).putShort((short) Integer.parseInt(value.toString())).array();
//                }
//                case "DINT" -> {
//                    writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(Integer.parseInt(value.toString())).array();
//                }
//                case "REAL" -> {
//                    writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putFloat(Float.parseFloat(value.toString())).array();
//                }
//                case "LREAL" -> {
//                    writeBuffer = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putDouble(Double.parseDouble(value.toString())).array();
//                }
//                case "SINT", "BYTE" -> {
//                    writeBuffer = new byte[]{(byte) Integer.parseInt(value.toString())};
//                }
//                case "BOOL" -> {
//                    byte[] original = connector.read(DaveArea.DB, db, 1, offset);
//                    byte b = original[0];
//                    int mask = 1 << bitIndex;
//                    boolean boolVal = Boolean.parseBoolean(value.toString());
//                    if (boolVal) {
//                        b |= mask;
//                    } else {
//                        b &= ~mask;
//                    }
//                    writeBuffer = new byte[]{b};
//                }
//                default -> throw new IllegalArgumentException("Unsupported type: " + type);
//            }
//
//            connector.write(DaveArea.DB, db, offset, writeBuffer);
//            System.out.println("Write successful at offset " + offset + " with value: " + value);
//
//        } catch (Exception e) {
//            System.err.println("Error writing to PLC: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//}
//
//

//package com.example.plcswing;
//
//import java.nio.ByteBuffer;
//import java.nio.ByteOrder;
//import java.util.List;
//
//import com.github.s7connector.api.DaveArea;
//import com.github.s7connector.api.S7Connector;
//import com.github.s7connector.api.factory.S7ConnectorFactory;
//
//public class PlcReader {
//
//    private static final boolean USE_SIMULATION = false;
//    private volatile boolean running = false;
//    private final DatabaseManager dbManager = new DatabaseManager();
//    private static final List<PlcDataField> fieldMap = List.of(
//    	    new PlcDataField(0, "INT"),     // a
//    	    new PlcDataField(2, "INT"),     // b
//    	    new PlcDataField(4, "INT"),     // c
//    	    new PlcDataField(6, "INT"),     // d
//    	    new PlcDataField(8, "INT"),     // d_1
//    	    new PlcDataField(10, "INT"),    // d_2
//    	    new PlcDataField(12, "INT"),    // d_3
//    	    new PlcDataField(14, "INT"),    // d_4
//    	    new PlcDataField(16, "INT"),   // real_a
//    	    new PlcDataField(18, "REAL"),
//    	    new PlcDataField(22, "DINT"),   // dint_1
//    	    new PlcDataField(26, "SINT"),   // bYTE_1
//    	    new PlcDataField(27, "BOOL", 0), new PlcDataField(27, "BOOL", 1),
//    	    new PlcDataField(27, "BOOL", 2), new PlcDataField(27, "BOOL", 3),
//    	    new PlcDataField(27, "BOOL", 4), new PlcDataField(27, "BOOL", 5),
//    	    new PlcDataField(27, "BOOL", 6), new PlcDataField(27, "BOOL", 7),
//    	    new PlcDataField(28, "LREAL")   // LONG_A
//    	);
//
//    public void startContinuousRead(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui, int intervalMillis) {
//        if (running) return;
//        running = true;
//
//        Thread t = new Thread(() -> {
//            while (running) {
//                readOnce(ip, rack, slot, db, start, ui);
//                try {
//                    Thread.sleep(intervalMillis);
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                    break;
//                }
//            }
//        });
//
//        t.setDaemon(true);
//        t.start();
//    }
//
//    public void stopReading() {
//        running = false;
//    }
//    
//    
//    
//    
//
//public void readOnce(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//
//	
//	
//    try (S7Connector connector = USE_SIMULATION ? null :
//            S7ConnectorFactory.buildTCPConnector()
//                    .withHost(ip)
//                    .withRack(rack)
//                    .withSlot(slot)
//                    .build()) {
//
//        int totalBytes = fieldMap.stream().mapToInt(f -> f.offset + f.length()).max().orElse(32);
//        byte[] data = USE_SIMULATION ? new byte[totalBytes] :
//                connector.read(DaveArea.DB, db, totalBytes, start);
//
//        StringBuilder output = new StringBuilder("Parsed values:\n");
//
//        for (PlcDataField field : fieldMap) {
//            try {
//                String valueStr = switch (field.type.toUpperCase()) {
//                    case "INT" -> Short.toString(ByteBuffer.wrap(data, field.offset, 2).order(ByteOrder.BIG_ENDIAN).getShort());
//                    case "DINT" -> Integer.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getInt());
//                    case "REAL" -> Float.toString(ByteBuffer.wrap(data, field.offset, 4).order(ByteOrder.BIG_ENDIAN).getFloat());
//                    case "LREAL" -> Double.toString(ByteBuffer.wrap(data, field.offset, 8).order(ByteOrder.BIG_ENDIAN).getDouble());
//                    case "SINT", "BYTE" -> Integer.toString(data[field.offset] & 0xFF);
//                    case "BOOL" -> {
//                        int mask = 1 << field.bitIndex;
//                        boolean bit = (data[field.offset] & mask) != 0;
//                        yield Boolean.toString(bit);
//                    }
//                    default -> "Unsupported";
//                };
//
//                output.append("Offset ").append(field.offset)
//                      .append(" [").append(field.type).append("]")
//                      .append(field.bitIndex >= 0 ? " Bit " + field.bitIndex : "")
//                      .append(": ").append(valueStr).append("\n");
//
//                dbManager.insertParsedValue(ip, field.offset, field.type, valueStr, field.bitIndex);
//
//            } catch (Exception e) {
//                output.append("Error reading offset ").append(field.offset).append(": ").append(e.getMessage()).append("\n");
//            }
//        }
//
//        ui.updateStatus(output.toString());
//        System.out.println(output);
//
//    } catch (Exception e) {
//        ui.updateStatus("Error: " + e.getMessage());
//        e.printStackTrace();
//    }
//}
//
//
//public void writeToPlc(String ip, int rack, int slot, int db, int start, int offset, String type, Object value, Integer bitIndex) {
//    try (S7Connector connector = S7ConnectorFactory.buildTCPConnector()
//            .withHost(ip)
//            .withRack(rack)
//            .withSlot(slot)
//            .build()) {
//
//        byte[] writeBuffer;
//
//        switch (type.toUpperCase()) {
//            case "INT" -> {
//                writeBuffer = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN).putShort((short) Integer.parseInt(value.toString())).array();
//            }
//            case "DINT" -> {
//                writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(Integer.parseInt(value.toString())).array();
//            }
//            case "REAL" -> {
//                writeBuffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putFloat(Float.parseFloat(value.toString())).array();
//            }
//            case "LREAL" -> {
//                writeBuffer = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putDouble(Double.parseDouble(value.toString())).array();
//            }
//            case "SINT", "BYTE" -> {
//                writeBuffer = new byte[]{(byte) Integer.parseInt(value.toString())};
//            }
//            case "BOOL" -> {
//                byte[] original = connector.read(DaveArea.DB, db, 1, offset);
//                byte b = original[0];
//                int mask = 1 << bitIndex;
//                boolean boolVal = Boolean.parseBoolean(value.toString());
//                if (boolVal) {
//                    b |= mask;
//                } else {
//                    b &= ~mask;
//                }
//                writeBuffer = new byte[]{b};
//            }
//            default -> throw new IllegalArgumentException("Unsupported type: " + type);
//        }
//
//        connector.write(DaveArea.DB, db, offset, writeBuffer);
//        System.out.println("Write successful at offset " + offset + " with value: " + value);
//
//    } catch (Exception e) {
//        System.err.println("Error writing to PLC: " + e.getMessage());
//        e.printStackTrace();
//    }
//}
//
//}
//

//package com.example.plcswing;
//
//import com.github.s7connector.api.DaveArea;
//import com.github.s7connector.api.S7Connector;
//import com.github.s7connector.api.factory.S7ConnectorFactory;
//
//public class PlcReader {
//
//    private static final boolean USE_SIMULATION = false;
//    private volatile boolean running = false;
//    private final DatabaseManager dbManager = new DatabaseManager();
//
//    public void startContinuousRead(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui, int intervalMillis) {
//        if (running) return;
//        running = true;
//
//        Thread t = new Thread(() -> {
//            while (running) {
//                readOnce(ip, rack, slot, db, start, ui);
//                try {
//                    Thread.sleep(intervalMillis);
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                    break;
//                }
//            }
//        });
//
//        t.setDaemon(true);
//        t.start();
//    }
//
//    public void stopReading() {
//        running = false;
//    }
//
//    public void readOnce(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//        try (S7Connector connector = USE_SIMULATION ? null :
//                S7ConnectorFactory.buildTCPConnector()
//                        .withHost(ip)
//                        .withRack(rack)
//                        .withSlot(slot)
//                        .build()) {
//
//            int byteCount = 18;
//            byte[] data;
//
//            if (USE_SIMULATION) {
//                data = new byte[]{0, 11, 65, 26, 0, 90, 0, 11, 0, 90, 0, 66, 0, 77, 0, 88, 0, 99};
//            } else {
//                data = connector.read(DaveArea.DB, db, byteCount, start);
//            }
//
//            StringBuilder output = new StringBuilder("Parsed values:\n");
//            for (int i = 0; i < data.length; i += 2) {
//                if (i + 1 >= data.length) break;
//                int value = ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);
//                int offset = start + i;
//                output.append("Offset ").append(offset).append(": ").append(value).append("\n");
//                dbManager.insertValue(ip, offset, value);
//            }
//
//            String result = output.toString();
//            System.out.println(result);
//            ui.updateStatus(result);
//
//        } catch (Exception e) {
//            ui.updateStatus("Error: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
//}

//package com.example.plcswing;
//
//import com.github.s7connector.api.DaveArea;
//import com.github.s7connector.api.S7Connector;
//import com.github.s7connector.api.factory.S7ConnectorFactory;
//
//import javax.swing.SwingUtilities;
//	
//public class PlcReader {
//
//    public void readSingleValue(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//        try (S7Connector connector = S7ConnectorFactory.buildTCPConnector()
//                .withHost(ip)
//                .withRack(rack)
//                .withSlot(slot)
//                .build()) {
//
//            SwingUtilities.invokeLater(() ->
//                    ui.updateStatus("Connected. Reading value at offset " + start + "..."));
//
////            byte[] data = connector.read(DaveArea.DB, db, 18, start);
////            System.out.println(data);
////            
//////            [0, 11, 65, 26, 0, 90, 0, 11, 0, 90, 0, 66, 0, 77, 0, 88, 0, 99]
////            int value = ((data[0] & 0xFF) << 8) | (data[1] & 0xFF);
//            
////          byte[] data = connector.read(DaveArea.DB, db, 18, start);
//
//            byte[] data = new byte[]{0, 11, 65, 26, 0, 90, 0, 11, 0, 90, 0, 66, 0, 77, 0, 88, 0, 99};
//
//            for (int i = 0; i < data.length; i += 2) {
//                int value = ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);
//                int offset = i; 
//                System.out.println("Value at offset " + offset + ": " + value);
//            }
//                
//            
//            
////            System.out.println(value);
////            SwingUtilities.invokeLater(() ->
////                    ui.updateStatus("Value at offset " + start + ": " + value));
//
//        } catch (Exception e) {
//            SwingUtilities.invokeLater(() ->
//                    ui.updateStatus("Error: " + e.getMessage()));
//            e.printStackTrace();
//        }
//    }
//}
//
//

//
//
//
//
//package com.example.plcswing;
//
//import com.github.s7connector.api.DaveArea;
//import com.github.s7connector.api.S7Connector;
//import com.github.s7connector.api.factory.S7ConnectorFactory;
//
//public class PlcReader {
//	public void connectAndRead(String ip, int rack, int slot, int db, int start, PlcMonitorUI ui) {
//		try (S7Connector connector = S7ConnectorFactory.buildTCPConnector().withHost(ip).withRack(rack).withSlot(slot)
//				.build()) {
//
//			ui.updateStatus("Connected. Reading data...");
//			System.out.println(connector);
////			while (true) {
//				
//				
//				// Read 6 bytes starting at offset 0 (3 values)
//				byte[] data = connector.read(DaveArea.DB, db, 2, start);
//
//				int value1 = ((data[0] & 0xFF) << 8) | (data[1] & 0xFF);
//				
//
//				ui.updateStatus("PLC Value: " + value1);
//
//				Thread.sleep(5000);
////			}
//		} catch (Exception e) {
//			ui.updateStatus("Could not connect: " + e.getMessage());
//			e.printStackTrace();
//		}
//	}
//}
