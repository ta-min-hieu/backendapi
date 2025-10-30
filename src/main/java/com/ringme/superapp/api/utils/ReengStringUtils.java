/**
 * $RCSfile$
 * $Revision: 11024 $
 * $Date: 2009-06-04 13:58:25 +0200 (jeu. 04 juin 2009) $
 *
 * Copyright 2003-2007 Jive Software.
 *
 * All rights reserved. Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.ringme.superapp.api.utils;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.text.DecimalFormat;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A collection of utility methods for String objects.
 */
public class ReengStringUtils {

    private static final Logger logger = LogManager.getLogger(ReengStringUtils.class);
    private static String[][] endcode = new String[][]{{";", "%3B"}, {"\\?", "%3F"}, {"/", "%2F"}, {":", "%3A"}, {"#", "%23"}, {"&", "%24"}, {"=", "%3D"}, {"\\+", "%2B"},
    {"$", "%26"}, {",", "%2C"}, {" ", "%20"}, {"%", "%25"}, {"<", "%3C"}, {">", "%3E"}, {"~", "%7E"}, {"\\[", "%5B"}, {"]", "%5D"}, {"\\(", "%28"}, {"\\)", "%29"},
    {"\"", "%22"}, {"\\{", "%7B"}, {"}", "%7D"}, {"|", "%7C"}, {"\\\\", "%5C"}, {"^", "%5E"}, {"`", "%60"}, {" ", "%20"}, {"-", "-"}, {"_", "_"}};
    private static String[][] unicode = new String[][]{{"�?", "A"}, {"À", "A"}, {"Ả", "A"}, {"Ã", "A"}, {"Ạ", "A"},
    {"á", "a"}, {"à", "a"}, {"ả", "a"}, {"ã", "a"}, {"ạ", "a"},
    {"Ó", "O"}, {"Ò", "O"}, {"Ỏ", "O"}, {"Õ", "O"}, {"Ọ", "O"},
    {"ó", "o"}, {"ò", "o"}, {"�?", "o"}, {"õ", "o"}, {"�?", "o"},
    {"Ă", "A"}, {"Ắ", "A"}, {"Ằ", "A"}, {"Ẳ", "A"}, {"Ẵ", "A"}, {"Ặ", "A"},
    {"ă", "a"}, {"ắ", "a"}, {"ằ", "a"}, {"ẳ", "a"}, {"ẵ", "a"}, {"ặ", "a"},
    {"Ô", "O"}, {"�?", "O"}, {"Ồ", "O"}, {"Ổ", "O"}, {"Ỗ", "O"}, {"Ộ", "O"},
    {"ô", "o"}, {"ố", "o"}, {"ồ", "o"}, {"ổ", "o"}, {"ỗ", "o"}, {"ộ", "o"},
    {"Â", "A"}, {"Ấ", "A"}, {"Ầ", "A"}, {"Ẩ", "A"}, {"Ẫ", "A"}, {"Ậ", "A"},
    {"â", "a"}, {"ấ", "a"}, {"ầ", "a"}, {"ẩ", "a"}, {"ẫ", "a"}, {"ậ", "a"},
    {"Ơ", "O"}, {"Ớ", "O"}, {"Ờ", "O"}, {"Ở", "O"}, {"Ỡ", "O"}, {"Ợ", "O"},
    {"ơ", "o"}, {"ớ", "o"}, {"�?", "o"}, {"ở", "o"}, {"ỡ", "o"}, {"ợ", "o"},
    {"É", "E"}, {"È", "E"}, {"Ẻ", "E"}, {"Ẽ", "E"}, {"Ẹ", "E"},
    {"é", "e"}, {"è", "e"}, {"ẻ", "e"}, {"ẽ", "e"}, {"ẹ", "e"},
    {"Ú", "U"}, {"Ù", "U"}, {"Ủ", "U"}, {"Ũ", "U"}, {"Ụ", "U"},
    {"ú", "u"}, {"ù", "u"}, {"ủ", "u"}, {"ũ", "u"}, {"ụ", "u"},
    {"Ê", "E"}, {"Ế", "E"}, {"Ề", "E"}, {"Ể", "E"}, {"Ễ", "E"}, {"Ệ", "E"},
    {"ê", "e"}, {"ế", "e"}, {"�?", "e"}, {"ể", "e"}, {"ễ", "e"}, {"ệ", "e"},
    {"Ư", "U"}, {"Ứ", "U"}, {"Ừ", "U"}, {"Ử", "U"}, {"Ữ", "U"}, {"Ự", "U"},
    {"ư", "u"}, {"ứ", "u"}, {"ừ", "u"}, {"ử", "u"}, {"ữ", "u"}, {"ự", "u"},
    {"�?", "I"}, {"Ì", "I"}, {"Ỉ", "I"}, {"Ĩ", "I"}, {"Ị", "I"},
    {"í", "i"}, {"ì", "i"}, {"ỉ", "i"}, {"ĩ", "i"}, {"ị", "i"},
    {"�?", "Y"}, {"Ỳ", "Y"}, {"Ỷ", "Y"}, {"Ỹ", "Y"}, {"Ỵ", "Y"}, {"�?", "D"},
    {"ý", "y"}, {"ỳ", "y"}, {"ỷ", "y"}, {"ỹ", "y"}, {"ỵ", "y"}, {"đ", "d"}

    };
    private static final char[] QUOTE_ENCODE = "&quot;".toCharArray();
    private static final char[] APOS_ENCODE = "&apos;".toCharArray();
    private static final char[] AMP_ENCODE = "&amp;".toCharArray();
    private static final char[] LT_ENCODE = "&lt;".toCharArray();
    private static final char[] GT_ENCODE = "&gt;".toCharArray();

    /**
     * Returns the name portion of a XMPP address. For example, for the address
     * "matt@jivesoftware.com/Smack", "matt" would be returned. If no username
     * is present in the address, the empty string will be returned.
     *
     * @param XMPPAddress the XMPP address.
     * @return the name portion of the XMPP address.
     */
    public static String parseName(String XMPPAddress) {
        if (XMPPAddress == null) {
            return null;
        }
        int atIndex = XMPPAddress.lastIndexOf("@");
        if (atIndex <= 0) {
            return "";
        } else {
            return XMPPAddress.substring(0, atIndex);
        }
    }

    /**
     * Returns the server portion of a XMPP address. For example, for the
     * address "matt@jivesoftware.com/Smack", "jivesoftware.com" would be
     * returned. If no server is present in the address, the empty string will
     * be returned.
     *
     * @param XMPPAddress the XMPP address.
     * @return the server portion of the XMPP address.
     */
    public static String parseServer(String XMPPAddress) {
        if (XMPPAddress == null) {
            return null;
        }
        int atIndex = XMPPAddress.lastIndexOf("@");
        // If the String ends with '@', return the empty string.
        if (atIndex + 1 > XMPPAddress.length()) {
            return "";
        }
        int slashIndex = XMPPAddress.indexOf("/");
        if (slashIndex > 0 && slashIndex > atIndex) {
            return XMPPAddress.substring(atIndex + 1, slashIndex);
        } else {
            return XMPPAddress.substring(atIndex + 1);
        }
    }

    public static void main(String[] args) {
        System.out.println(ReengStringUtils.escapeForXML("xxxx chào anh hỡi <script>''dd</script>"));
        System.out.println(StringEscapeUtils.escapeXml("xxxx chào anh hỡi <script>dd</script>"));
        System.out.println(StringEscapeUtils.escapeHtml("xxxx chào anh hỡi <script>dd</script>"));
    }

    /**
     * Returns the resource portion of a XMPP address. For example, for the
     * address "matt@jivesoftware.com/Smack", "Smack" would be returned. If no
     * resource is present in the address, the empty string will be returned.
     *
     * @param XMPPAddress the XMPP address.
     * @return the resource portion of the XMPP address.
     */
    public static String parseResource(String XMPPAddress) {
        if (XMPPAddress == null) {
            return null;
        }
        int slashIndex = XMPPAddress.indexOf("/");
        if (slashIndex + 1 > XMPPAddress.length() || slashIndex < 0) {
            return "";
        } else {
            return XMPPAddress.substring(slashIndex + 1);
        }
    }

    /**
     * Returns the XMPP address with any resource information removed. For
     * example, for the address "matt@jivesoftware.com/Smack",
     * "matt@jivesoftware.com" would be returned.
     *
     * @param XMPPAddress the XMPP address.
     * @return the bare XMPP address without resource information.
     */
    public static String parseBareAddress(String XMPPAddress) {
        if (XMPPAddress == null) {
            return null;
        }
        int slashIndex = XMPPAddress.indexOf("/");
        if (slashIndex < 0) {
            return XMPPAddress;
        } else if (slashIndex == 0) {
            return "";
        } else {
            return XMPPAddress.substring(0, slashIndex);
        }
    }

    /**
     * Escapes the node portion of a JID according to "JID Escaping" (JEP-0106).
     * Escaping replaces characters prohibited by node-prep with escape
     * sequences, as follows:
     * <p>
     *
     * <table border="1">
     * <tr>
     * <td><b>Unescaped Character</b></td>
     * <td><b>Encoded Sequence</b></td>
     * </tr>
     * <tr>
     * <td>&lt;space&gt;</td>
     * <td>\20</td>
     * </tr>
     * <tr>
     * <td>"</td>
     * <td>\22</td>
     * </tr>
     * <tr>
     * <td>&</td>
     * <td>\26</td>
     * </tr>
     * <tr>
     * <td>'</td>
     * <td>\27</td>
     * </tr>
     * <tr>
     * <td>/</td>
     * <td>\2f</td>
     * </tr>
     * <tr>
     * <td>:</td>
     * <td>\3a</td>
     * </tr>
     * <tr>
     * <td>&lt;</td>
     * <td>\3c</td>
     * </tr>
     * <tr>
     * <td>&gt;</td>
     * <td>\3e</td>
     * </tr>
     * <tr>
     * <td>@</td>
     * <td>\40</td>
     * </tr>
     * <tr>
     * <td>\</td>
     * <td>\5c</td>
     * </tr>
     * </table>
     * <p>
     *
     * This process is useful when the node comes from an external source that
     * doesn't conform to nodeprep. For example, a username in LDAP may be "Joe
     * Smith". Because the &lt;space&gt; character isn't a valid part of a node,
     * the username should be escaped to "Joe\20Smith" before being made into a
     * JID (e.g. "joe\20smith@example.com" after case-folding, etc. has been
     * applied).
     * <p>
     *
     * All node escaping and un-escaping must be performed manually at the
     * appropriate time; the JID class will not escape or un-escape
     * automatically.
     *
     * @param node the node.
     * @return the escaped version of the node.
     */
//	public static String escapeNode(String node) {
//		if (node == null) {
//			return null;
//		}
//		StringBuilder buf = new StringBuilder(node.length() + 8);
//		for (int i = 0, n = node.length(); i < n; i++) {
//			char c = node.charAt(i);
//			switch (c) {
//			case '"':
//				buf.append("\\22");
//				break;
//			case '&':
//				buf.append("\\26");
//				break;
//			case '\'':
//				buf.append("\\27");
//				break;
//			case '/':
//				buf.append("\\2f");
//				break;
//			case ':':
//				buf.append("\\3a");
//				break;
//			case '<':
//				buf.append("\\3c");
//				break;
//			case '>':
//				buf.append("\\3e");
//				break;
//			case '@':
//				buf.append("\\40");
//				break;
//			case '\\':
//				buf.append("\\5c");
//				break;
//			default: {
//				if (Character.isWhitespace(c)) {
//					buf.append("\\20");
//				} else {
//					buf.append(c);
//				}
//			}
//			}
//		}
//		return buf.toString();
//	}
    /**
     * Un-escapes the node portion of a JID according to "JID Escaping"
     * (JEP-0106).
     * <p>
     * Escaping replaces characters prohibited by node-prep with escape
     * sequences, as follows:
     * <p>
     *
     * <table border="1">
     * <tr>
     * <td><b>Unescaped Character</b></td>
     * <td><b>Encoded Sequence</b></td>
     * </tr>
     * <tr>
     * <td>&lt;space&gt;</td>
     * <td>\20</td>
     * </tr>
     * <tr>
     * <td>"</td>
     * <td>\22</td>
     * </tr>
     * <tr>
     * <td>&</td>
     * <td>\26</td>
     * </tr>
     * <tr>
     * <td>'</td>
     * <td>\27</td>
     * </tr>
     * <tr>
     * <td>/</td>
     * <td>\2f</td>
     * </tr>
     * <tr>
     * <td>:</td>
     * <td>\3a</td>
     * </tr>
     * <tr>
     * <td>&lt;</td>
     * <td>\3c</td>
     * </tr>
     * <tr>
     * <td>&gt;</td>
     * <td>\3e</td>
     * </tr>
     * <tr>
     * <td>@</td>
     * <td>\40</td>
     * </tr>
     * <tr>
     * <td>\</td>
     * <td>\5c</td>
     * </tr>
     * </table>
     * <p>
     *
     * This process is useful when the node comes from an external source that
     * doesn't conform to nodeprep. For example, a username in LDAP may be "Joe
     * Smith". Because the &lt;space&gt; character isn't a valid part of a node,
     * the username should be escaped to "Joe\20Smith" before being made into a
     * JID (e.g. "joe\20smith@example.com" after case-folding, etc. has been
     * applied).
     * <p>
     *
     * All node escaping and un-escaping must be performed manually at the
     * appropriate time; the JID class will not escape or un-escape
     * automatically.
     *
     * @param node the escaped version of the node.
     * @return the un-escaped version of the node.
     */
//	public static String unescapeNode(String node) {
//		if (node == null) {
//			return null;
//		}
//		char[] nodeChars = node.toCharArray();
//		StringBuilder buf = new StringBuilder(nodeChars.length);
//		for (int i = 0, n = nodeChars.length; i < n; i++) {
//			compare: {
//				char c = node.charAt(i);
//				if (c == '\\' && i + 2 < n) {
//					char c2 = nodeChars[i + 1];
//					char c3 = nodeChars[i + 2];
//					if (c2 == '2') {
//						switch (c3) {
//						case '0':
//							buf.append(' ');
//							i += 2;
//							break compare;
//						case '2':
//							buf.append('"');
//							i += 2;
//							break compare;
//						case '6':
//							buf.append('&');
//							i += 2;
//							break compare;
//						case '7':
//							buf.append('\'');
//							i += 2;
//							break compare;
//						case 'f':
//							buf.append('/');
//							i += 2;
//							break compare;
//						}
//					} else if (c2 == '3') {
//						switch (c3) {
//						case 'a':
//							buf.append(':');
//							i += 2;
//							break compare;
//						case 'c':
//							buf.append('<');
//							i += 2;
//							break compare;
//						case 'e':
//							buf.append('>');
//							i += 2;
//							break compare;
//						}
//					} else if (c2 == '4') {
//						if (c3 == '0') {
//							buf.append("@");
//							i += 2;
//							break compare;
//						}
//					} else if (c2 == '5') {
//						if (c3 == 'c') {
//							buf.append("\\");
//							i += 2;
//							break compare;
//						}
//					}
//				}
//				buf.append(c);
//			}
//		}
//		return buf.toString();
//	}
    /**
     * Escapes all necessary characters in the String so that it can be used in
     * an XML doc.
     *
     * @param string the string to escape.
     * @return the string with appropriate characters escaped.
     */
    public static String escapeForXML(String string) {
        if (string == null) {
            return null;
        }
        char ch;
        int i = 0;
        int last = 0;
        char[] input = string.toCharArray();
        int len = input.length;
        StringBuilder out = new StringBuilder((int) (len * 1.3));
        for (; i < len; i++) {
            ch = input[i];
            if (ch > '>') {
            } else if (ch == '<') {
                if (i > last) {
                    out.append(input, last, i - last);
                }
                last = i + 1;
                out.append(LT_ENCODE);
            } else if (ch == '>') {
                if (i > last) {
                    out.append(input, last, i - last);
                }
                last = i + 1;
                out.append(GT_ENCODE);
            } else if (ch == '&') {
                if (i > last) {
                    out.append(input, last, i - last);
                }
                // Do nothing if the string is of the form &#235; (unicode
                // value)
                if (!(len > i + 5 && input[i + 1] == '#' && Character.isDigit(input[i + 2]) && Character.isDigit(input[i + 3]) && Character.isDigit(input[i + 4]) && input[i + 5] == ';')) {
                    last = i + 1;
                    out.append(AMP_ENCODE);
                }
            } else if (ch == '"') {
                if (i > last) {
                    out.append(input, last, i - last);
                }
                last = i + 1;
                out.append(QUOTE_ENCODE);
            } else if (ch == '\'') {
                if (i > last) {
                    out.append(input, last, i - last);
                }
                last = i + 1;
                out.append(APOS_ENCODE);
            }
        }
        if (last == 0) {
            return string;
        }
        if (i > last) {
            out.append(input, last, i - last);
        }
        return out.toString();
    }

    /**
     * Used by the hash method.
     */
    private static MessageDigest digest = null;

    /**
     * Hashes a String using the SHA-1 algorithm and returns the result as a
     * String of hexadecimal numbers. This method is synchronized to avoid
     * excessive MessageDigest object creation. If calling this method becomes a
     * bottleneck in your code, you may wish to maintain a pool of MessageDigest
     * objects instead of using this method.
     * <p>
     * A hash is a one-way function -- that is, given an input, an output is
     * easily computed. However, given the output, the input is almost
     * impossible to compute. This is useful for passwords since we can store
     * the hash and a hacker will then have a very hard time determining the
     * original password.
     *
     * @param data the String to compute the hash of.
     * @return a hashed version of the passed-in String
     */
    public synchronized static String hash(String data) {
        if (digest == null) {
            try {
                digest = MessageDigest.getInstance("SHA-1");
            } catch (Exception nsae) {
                logger.error("ex", nsae);
                System.err.println("Failed to load the SHA-1 MessageDigest. " + "Jive will be unable to function normally.");
            }
        }
        // Now, compute hash.
        if (digest != null) {
            try {
                digest.update(data.getBytes("UTF-8"));
            } catch (Exception e) {
                System.err.println(e);
            }
            return encodeHex(digest.digest());
        }
        return "";
    }

    /**
     * Encodes an array of bytes as String representation of hexadecimal.
     *
     * @param bytes an array of bytes to convert to a hex string.
     * @return generated hex string.
     */
    public static String encodeHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);

        for (byte aByte : bytes) {
            if (((int) aByte & 0xff) < 0x10) {
                hex.append("0");
            }
            hex.append(Integer.toString((int) aByte & 0xff, 16));
        }

        return hex.toString();
    }

    /**
     * Encodes a String as a base64 String.
     *
     * @param data a String to encode.
     * @return a base64 encoded String.
     */
    public static String encodeBase64(String data) {
        byte[] bytes = null;
        try {
            bytes = data.getBytes("ISO-8859-1");
        } catch (UnsupportedEncodingException uee) {
            logger.error("ex", uee);

        }
        return encodeBase64(bytes);
    }

    /**
     * Encodes a byte array into a base64 String.
     *
     * @param data a byte array to encode.
     * @return a base64 encode String.
     */
    public static String encodeBase64(byte[] data) {
        return encodeBase64(data, false);
    }

    /**
     * Encodes a byte array into a bse64 String.
     *
     * @param data The byte arry to encode.
     * @param lineBreaks True if the encoding should contain line breaks and
     * false if it should not.
     * @return A base64 encoded String.
     */
    public static String encodeBase64(byte[] data, boolean lineBreaks) {
        return encodeBase64(data, 0, data.length, lineBreaks);
    }

    /**
     * Encodes a byte array into a bse64 String.
     *
     * @param data The byte arry to encode.
     * @param offset the offset of the bytearray to begin encoding at.
     * @param len the length of bytes to encode.
     * @param lineBreaks True if the encoding should contain line breaks and
     * false if it should not.
     * @return A base64 encoded String.
     */
    public static String encodeBase64(byte[] data, int offset, int len, boolean lineBreaks) {
        return "";// Base64.encodeBytes(data, offset, len, (lineBreaks ?
        // Base64.NO_OPTIONS : Base64.DONT_BREAK_LINES));
    }

    /**
     * Decodes a base64 String.
     *
     * @param data a base64 encoded String to decode.
     * @return the decoded String.
     */
    public static byte[] decodeBase64(String data) {
        return null;// Base64.decode(data);
    }

    /**
     * Pseudo-random number generator object for use with randomString(). The
     * Random class is not considered to be cryptographically secure, so only
     * use these random Strings for low to medium security applications.
     */
    private static Random randGen = new Random();

    /**
     * Array of numbers and letters of mixed case. Numbers appear in the list
     * twice so that there is a more equal chance that a number will be picked.
     * We can use the array to get a random number or letter by picking a random
     * array index.
     */
    private static char[] numbersAndLetters = ("0123456789abcdefghijklmnopqrstuvwxyz" + "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ").toCharArray();

    /**
     * Returns a random String of numbers and letters (lower and upper case) of
     * the specified length. The method uses the Random class that is built-in
     * to Java which is suitable for low to medium grade security uses. This
     * means that the output is only pseudo random, i.e., each number is
     * mathematically generated so is not truly random.
     * <p>
     *
     * The specified length must be at least one. If not, the method will return
     * null.
     *
     * @param length the desired length of the random String to return.
     * @return a random String of numbers and letters of the specified length.
     */
    public static String randomString(int length) {
        if (length < 1) {
            return null;
        }
        // Create a char buffer to put random letters and numbers in.
        char[] randBuffer = new char[length];
        for (int i = 0; i < randBuffer.length; i++) {
            randBuffer[i] = numbersAndLetters[randGen.nextInt(71)];
        }
        return new String(randBuffer);
    }

    private ReengStringUtils() {
        // Not instantiable.
    }

    // nhung
    // public static String unescapeXML(String str) {
    // if (str == null || str.length() == 0)
    // return "";
    //
    // StringBuffer buf = new StringBuffer();
    // int len = str.length();
    // for (int i = 0; i < len; ++i) {
    // char c = str.charAt(i);
    // if (c == '&') {
    // int pos = str.indexOf(";", i);
    // if (pos == -1) { // Really evil
    // buf.append('&');
    // } else if (str.charAt(i + 1) == '#') {
    // int val = Integer.parseInt(str.substring(i + 2, pos), 16);
    // buf.append((char) val);
    // i = pos;
    // } else {
    // String substr = str.substring(i, pos + 1);
    // if (substr.equals("&amp;"))
    // buf.append('&');
    // else if (substr.equals("&lt;"))
    // buf.append('<');
    // else if (substr.equals("&gt;"))
    // buf.append('>');
    // else if (substr.equals("&quot;"))
    // buf.append('"');
    // else if (substr.equals("&apos;"))
    // buf.append('\'');
    // else
    // // ????
    // buf.append(substr);
    // i = pos;
    // }
    // } else {
    // buf.append(c);
    // }
    // }
    // return buf.toString();
    // }
    public static String createTempContentText(String contentName) {
        if (org.apache.commons.lang.StringUtils.isEmpty(contentName)) {
            return contentName;
        }
        contentName = org.apache.commons.lang.StringUtils.lowerCase(contentName);
        contentName = contentName.trim().replaceAll(" ", "_");
        contentName = replaceUnicode(contentName);
        contentName = replaceCharNotACSII(contentName);

        for (int i = 0; i < endcode.length; i++) {
            if (contentName.indexOf(endcode[i][1]) > 0) {
                if ("_".equals(endcode[i][1])) {
                    continue;
                }
                contentName = contentName.replaceAll(endcode[i][1], "_");
            }
            if (contentName.indexOf(endcode[i][0]) > 0) {
                if ("_".equals(endcode[i][0])) {
                    continue;
                }
                contentName = contentName.replaceAll(endcode[i][0], "_");
            }
        }

        return contentName;
    }

    public static String replaceCharNotACSII(String info) {
        String ret = "";
        int t;
        for (int i = 0; i < info.length(); i++) {
            t = (int) info.charAt(i);
            if ((t == 32) || (t == 47) || ((t >= 48) && (t <= 57)) || ((t >= 65) && (t <= 122))) {
                ret += info.charAt(i);
            }
        }
        return ret;
    }

    public static String replaceUnicode(String strDesc) {
        if (org.apache.commons.lang.StringUtils.isEmpty(strDesc)) {
            return strDesc;
        }
        for (int i = 0; i < unicode.length; i++) {
            strDesc = strDesc.replaceAll(unicode[i][0], unicode[i][1]);
        }
        return strDesc;
    }

    public static String getContent(String message, String regex) {
        message = message.trim().toUpperCase();
        String content = null;
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(message);

        if (matcher.find()) {
            content = matcher.group(0);
            if (!org.apache.commons.lang.StringUtils.isEmpty(content)) {
                content = content.trim();
            }
        }
        return content;
    }

    public static String customFormat(String pattern, double value) {
        DecimalFormat myFormatter = new DecimalFormat(pattern);
        return myFormatter.format(value);
    }
}
