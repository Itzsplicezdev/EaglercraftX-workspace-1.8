package hylex;

public final class StructureCodec {

	private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

	private StructureCodec() {
	}

	private static int value(char c) {
		if (c >= 'A' && c <= 'Z') {
			return c - 'A';
		} else if (c >= 'a' && c <= 'z') {
			return c - 'a' + 26;
		} else if (c >= '0' && c <= '9') {
			return c - '0' + 52;
		} else if (c == '+') {
			return 62;
		} else if (c == '/') {
			return 63;
		}
		throw new IllegalArgumentException("bad structure data character '" + c + "'");
	}

	public static byte[] fromBase64(String[] segments) {
		StringBuilder sb = new StringBuilder();
		for (String s : segments) {
			sb.append(s);
		}
		int n = sb.length();
		int full = n / 4, rest = n % 4;
		byte[] out = new byte[full * 3 + (rest == 0 ? 0 : rest - 1)];
		int o = 0, i = 0;
		for (int g = 0; g < full; ++g, i += 4) {
			int v = (value(sb.charAt(i)) << 18) | (value(sb.charAt(i + 1)) << 12) | (value(sb.charAt(i + 2)) << 6)
					| value(sb.charAt(i + 3));
			out[o++] = (byte) (v >> 16);
			out[o++] = (byte) (v >> 8);
			out[o++] = (byte) v;
		}
		if (rest == 2) {
			int v = (value(sb.charAt(i)) << 18) | (value(sb.charAt(i + 1)) << 12);
			out[o++] = (byte) (v >> 16);
		} else if (rest == 3) {
			int v = (value(sb.charAt(i)) << 18) | (value(sb.charAt(i + 1)) << 12) | (value(sb.charAt(i + 2)) << 6);
			out[o++] = (byte) (v >> 16);
			out[o++] = (byte) (v >> 8);
		} else if (rest == 1) {
			throw new IllegalArgumentException("truncated structure data");
		}
		return out;
	}

	public static short[] decode(String[] segments, int total) {
		byte[] b = fromBase64(segments);
		short[] cells = new short[total];
		int pos = 0, cell = 0;
		while (pos < b.length && cell < total) {
			int run = 0, shift = 0, v;
			do {
				v = b[pos++] & 0xFF;
				run |= (v & 0x7F) << shift;
				shift += 7;
			} while ((v & 0x80) != 0);
			int idx = 0;
			shift = 0;
			do {
				v = b[pos++] & 0xFF;
				idx |= (v & 0x7F) << shift;
				shift += 7;
			} while ((v & 0x80) != 0);
			for (int k = 0; k < run && cell < total; ++k) {
				cells[cell++] = (short) idx;
			}
		}
		if (cell != total) {
			throw new IllegalStateException("structure data holds " + cell + " cells, expected " + total);
		}
		return cells;
	}
}
