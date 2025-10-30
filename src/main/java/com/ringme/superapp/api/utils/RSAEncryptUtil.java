package com.ringme.superapp.api.utils;

import org.apache.commons.codec.binary.Base64;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.EncodedKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

/**
 * <p>
 * Title: RSAEncryptUtil
 * </p>
 * <p>
 * Description: Utility class that helps encrypt and decrypt strings using RSA
 * algorithm
 * </p>
 *
 * @author Aviran Mordo http://aviran.mordos.com
 * @version 1.0
 */
public class RSAEncryptUtil {

    protected static final String ALGORITHM = "RSA";
    private static final Logger logger = LogManager.getLogger(RSAEncryptUtil.class);

    public RSAEncryptUtil() {
        init();
    }

    /**
     * Init java security to add BouncyCastle as an RSA provider
     */
    public static void init() {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * Generate key which contains a pair of privae and public key using 1024
     * bytes
     *
     * @return key pair
     * @throws NoSuchAlgorithmException
     */
    public static KeyPair generateRSAKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance(ALGORITHM);
        keyGen.initialize(1024);
        KeyPair key = keyGen.generateKeyPair();

        return key;
    }

    /**
     * Encrypt a text using public key.
     *
     * @param text The original unencrypted text
     * @param key  The public key
     * @return Encrypted text
     * @throws Exception
     */
    public static byte[] encrypt(byte[] text, PublicKey key) throws Exception {
        //
        // get an RSA cipher object and print the provider
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");

        // encrypt the plaintext using the public key
        cipher.init(Cipher.ENCRYPT_MODE, key);
        return cipher.doFinal(text);
    }

    /**
     * Encrypt a text using public key. The result is enctypted BASE64 encoded
     * text
     *
     * @param text The original unencrypted text
     * @param key  The public key
     * @return Encrypted text encoded as BASE64
     * @throws Exception
     */
    public static String encrypt(String text, PublicKey key) throws Exception {
        String encryptedText;
        byte[] cipherText = encrypt(text.getBytes("UTF8"), key);
        encryptedText = encodeBASE64(cipherText);
        return encryptedText;
    }

    /**
     * Decrypt text using private key
     *
     * @param text The encrypted text
     * @param key  The private key
     * @return The unencrypted text
     * @throws Exception
     */
    public static byte[] decrypt(byte[] text, PrivateKey key) throws Exception {
        // decrypt the text using the private key
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] dectyptedText = cipher.doFinal(text);
        return dectyptedText;

    }

    /**
     * Decrypt BASE64 encoded text using private key
     *
     * @param text The encrypted text, encoded as BASE64
     * @param key  The private key
     * @return The unencrypted text encoded as UTF8
     * @throws Exception
     */
    public static String decrypt(String text, PrivateKey key) throws Exception {
        String result;
        // decrypt the text using the private key
        byte[] dectyptedText = decrypt(decodeBASE64(text), key);
        result = new String(dectyptedText, "UTF8");
        return result;

    }

    /**
     * Convert a Key to string encoded as BASE64
     *
     * @param key The key (private or public)
     * @return A string representation of the key
     */
    public static String getKeyAsString(Key key) {
        // Get the bytes of the key
        byte[] keyBytes = key.getEncoded();
        return encodeBASE64(keyBytes);
    }

    /**
     * Generates Private Key from BASE64 encoded string
     *
     * @param key BASE64 encoded string which represents the key
     * @return The PrivateKey
     * @throws Exception
     */
    public static PrivateKey getPrivateKeyFromString(String key) {
        try {
            key = key.replace("-----BEGIN RSA PRIVATE KEY-----", "")
                    .replace("-----END RSA PRIVATE KEY-----", "")
                    .replaceAll("\\s+", "");
            KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
            EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(decodeBASE64(key));
            PrivateKey privateKey = keyFactory.generatePrivate(privateKeySpec);
            return privateKey;
        } catch (Exception e) {
            logger.error("getPrivateKeyFromString|Key|" + key + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }


    /**
     * Generates Public Key from BASE64 encoded string
     *
     * @param key BASE64 encoded string which represents the key
     * @return The PublicKey
     * @throws Exception
     */
    public static PublicKey getPublicKeyFromString(String key) throws Exception {
        key = key.replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(decodeBASE64(key));
        PublicKey publicKey = keyFactory.generatePublic(publicKeySpec);
        return publicKey;
    }

    /**
     * Encode bytes array to BASE64 string
     *
     * @param bytes
     * @return Encoded string
     */
    private static String encodeBASE64(byte[] bytes) {
        // BASE64Encoder b64 = new BASE64Encoder();
        // return b64.encode(bytes, false);
        return Base64.encodeBase64String(bytes);
    }

    /**
     * Decode BASE64 encoded string to bytes array
     *
     * @param text The string
     * @return Bytes array
     * @throws IOException
     */
    private static byte[] decodeBASE64(String text) throws IOException {
        // BASE64Decoder b64 = new BASE64Decoder();
        // return b64.decodeBuffer(text);
        return Base64.decodeBase64(text);
//        return java.util.Base64.getDecoder().decode(text);
    }

    /**
     * Encrypt file using 1024 RSA encryption
     *
     * @param srcFileName  Source file name
     * @param destFileName Destination file name
     * @param key          The key. For encryption this is the Private Key and for
     *                     decryption this is the public key
     * @throws Exception
     */
    public static void encryptFile(String srcFileName, String destFileName, PublicKey key) throws Exception {
        encryptDecryptFile(srcFileName, destFileName, key, Cipher.ENCRYPT_MODE);
    }

    /**
     * Decrypt file using 1024 RSA encryption
     *
     * @param srcFileName  Source file name
     * @param destFileName Destination file name
     * @param key          The key. For encryption this is the Private Key and for
     *                     decryption this is the public key
     * @throws Exception
     */
    public static void decryptFile(String srcFileName, String destFileName, PrivateKey key) throws Exception {
        encryptDecryptFile(srcFileName, destFileName, key, Cipher.DECRYPT_MODE);
    }

    /**
     * Encrypt and Decrypt files using 1024 RSA encryption
     *
     * @param srcFileName  Source file name
     * @param destFileName Destination file name
     * @param key          The key. For encryption this is the Private Key and for
     *                     decryption this is the public key
     * @param cipherMode   Cipher Mode
     * @throws Exception
     */
    public static void encryptDecryptFile(String srcFileName, String destFileName, Key key, int cipherMode) throws Exception {
        OutputStream outputWriter = null;
        InputStream inputReader = null;
        try {
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            String textLine = null;
            // RSA encryption data size limitations are slightly less than the
            // key modulus size,
            // depending on the actual padding scheme used (e.g. with 1024 bit
            // (128 byte) RSA key,
            // the size limit is 117 bytes for PKCS#1 v 1.5 padding.
            // (http://www.jensign.com/JavaScience/dotnet/RSAEncrypt/)
            byte[] buf = cipherMode == Cipher.ENCRYPT_MODE ? new byte[100] : new byte[128];
            int bufl;
            // init the Cipher object for Encryption...
            cipher.init(cipherMode, key);

            // start FileIO
            outputWriter = new FileOutputStream(destFileName);
            inputReader = new FileInputStream(srcFileName);
            while ((bufl = inputReader.read(buf)) != -1) {
                byte[] encText = null;
                if (cipherMode == Cipher.ENCRYPT_MODE) {
                    encText = encrypt(copyBytes(buf, bufl), (PublicKey) key);
                } else {
                    encText = decrypt(copyBytes(buf, bufl), (PrivateKey) key);
                }
                outputWriter.write(encText);
            }
            outputWriter.flush();
        } catch (Exception e) {
            logger.error("Exception", e);
        } finally {

            if (outputWriter != null) {
                outputWriter.close();
            }
            if (inputReader != null) {
                inputReader.close();
            }

        }
    }

    public static byte[] copyBytes(byte[] arr, int length) {
        byte[] newArr;
        if (arr.length == length) {
            newArr = arr;
        } else {
            newArr = new byte[length];
            for (int i = 0; i < length; i++) {
                newArr[i] = (byte) arr[i];
            }
        }
        return newArr;
    }

    /**
     * Sinh chữ ký ( Đã endcode Base 64 )
     *
     * @param data       các trường ghép vào nhau theo quy định
     * @param privateKey
     * @return chữ ký đã encode base64
     */
    public static String generateSignBase64(String data, PrivateKey privateKey) {

        String encryptData = "";
        try {
            Signature s = Signature.getInstance("SHA1withRSA");
            s.initSign(privateKey);
            s.update(data.getBytes());
            byte[] signature = s.sign();
            // Encrypt data
            encryptData = new String(Base64.encodeBase64(signature));
        } catch (NoSuchAlgorithmException | InvalidKeyException | SignatureException e) {
            logger.error("Exception when generate signature", e);
        }
        return encryptData;
    }

    /**
     * Xác thực chữ ký
     *
     * @param plainText  các trường ghép vào nhau theo quy định
     * @param signBase64 chữ ký bản tin cần verify đã encode base64
     * @param publicKey  public key được cung cấp
     * @return
     */
    public static boolean verifySign(String plainText, String signBase64, PublicKey publicKey) {

        try {
            // decode base64
            byte[] signBytes = Base64.decodeBase64(signBase64.getBytes());
            Signature sig = Signature.getInstance("SHA1WithRSA");
            sig.initVerify(publicKey);
            sig.update(plainText.getBytes());

            return sig.verify(signBytes);
        } catch (NoSuchAlgorithmException | InvalidKeyException | SignatureException e) {
            logger.error("Exception when verify signature", e);
        }
        return false;
    }

    public static String readFileAsString(String filePath) throws IOException {
        StringBuffer fileData = new StringBuffer(1000);
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        char[] buf = new char[1024];
        int numRead;
        while ((numRead = reader.read(buf)) != -1) {
            String readData = String.valueOf(buf, 0, numRead);
            fileData.append(readData);
            buf = new char[1024];
        }
        reader.close();
        logger.info("readFileAsString|" + fileData.toString());
        return fileData.toString();
    }

    public static String encryptAES(String data, String secretKey) throws Exception {
        SecretKey key = getAESKeySpec(secretKey);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encryptedBytes = cipher.doFinal(data.getBytes());
        return java.util.Base64.getEncoder().encodeToString(encryptedBytes);
    }
    public static String encryptAES(String data, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encryptedBytes = cipher.doFinal(data.getBytes());
        return java.util.Base64.getEncoder().encodeToString(encryptedBytes);
    }

    // B2: Giải mã AES
    public static String decryptAES(String encryptedData, String secretKey) throws Exception {
        SecretKey key = getAESKeySpec(secretKey);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decryptedBytes = cipher.doFinal(java.util.Base64.getDecoder().decode(encryptedData));
        return new String(decryptedBytes);
    }
    public static String decryptAES(String encryptedData, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decryptedBytes = cipher.doFinal(java.util.Base64.getDecoder().decode(encryptedData));
        return new String(decryptedBytes);
    }

    private static SecretKeySpec getAESKeySpec(String secretKey) throws Exception {
        byte[] key = secretKey.getBytes(StandardCharsets.UTF_8);
        if (key.length != 32) {
            throw new IllegalArgumentException("Khóa phải có độ dài 32 byte (AES-256).");
        }
        return new SecretKeySpec(key, ALGORITHM);
    }
    // B2: Sinh khóa AES
    public static String AESKeyGenV2() throws NoSuchAlgorithmException {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(128, new SecureRandom());
            SecretKey secretKey = keyGen.generateKey();
            return byteToHex(secretKey.getEncoded());
        } catch (NoSuchAlgorithmException noSuchAlgo) {
            logger.error(noSuchAlgo.getMessage());
        }
        return null;
    }

    public static String decryptAESV2(String dataEncrypt, String key) throws Exception {
        String dataDecrypted = new String();
        try {
            Cipher aesCipher = Cipher.getInstance("AES");
            byte[] raw = hexToBytes(key);
            SecretKeySpec skeySpec = new SecretKeySpec(raw, "AES");
            byte[] decordedValue = DatatypeConverter.parseBase64Binary(dataEncrypt);
            aesCipher.init(Cipher.DECRYPT_MODE, skeySpec, aesCipher.getParameters());
            byte[] byteDecryptedText = aesCipher.doFinal(decordedValue);
            dataDecrypted = new String(byteDecryptedText);
            return dataDecrypted;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException |
                 InvalidKeyException | InvalidAlgorithmParameterException |
                 IllegalBlockSizeException | BadPaddingException ex) {
            logger.error(ex.getMessage());
        }
        return dataDecrypted;
    }

    public static String encryptAESV2(String data, String key) throws Exception {
        String dataEncrypted = new String();
        try {
            Cipher aesCipher = Cipher.getInstance("AES");
            byte[] raw = hexToBytes(key);
            SecretKeySpec skeySpec = new SecretKeySpec(raw, "AES");
            aesCipher.init(Cipher.ENCRYPT_MODE, skeySpec);
            byte[] byteDataToEncrypt = data.getBytes();
            byte[] byteCipherText = aesCipher.doFinal(byteDataToEncrypt);
            dataEncrypted = DatatypeConverter.printBase64Binary(byteCipherText);
            return dataEncrypted;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException |
                 InvalidKeyException | IllegalBlockSizeException |
                 BadPaddingException ex) {
            logger.error(ex.getMessage());
        }
        return dataEncrypted;
    }
    public static SecretKey generateAESKey() throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
        keyGen.init(128);
        return keyGen.generateKey();
    }
    private static byte[] hexToBytes(String hex) {
        return hexToBytes(hex.toCharArray());
    }
    private static byte[] hexToBytes(char[] hex) {
        int length = hex.length / 2;
        byte[] raw = new byte[length];
        for (int i = 0; i < length; i++) {
            int high = Character.digit(hex[i * 2], 16);
            int low = Character.digit(hex[i * 2 + 1], 16);
            int value = (high << 4) | low;
            if (value > 127) {
                value -= 256;
            }
            raw[i] = (byte) value;
        }
        return raw;
    }
    public static String byteToHex(byte[] data) {
        StringBuilder buf = new StringBuilder();
        for (int i = 0; i < data.length; i++) {
            int halfbyte = (data[i] >>> 4) & 0x0F;
            int two_halfs = 0;
            do {
                if ((0 <= halfbyte) && (halfbyte <= 9)) {
                    buf.append((char) ('0' + halfbyte));
                } else {
                    buf.append((char) ('a' + (halfbyte - 10)));
                }
                halfbyte = data[i] & 0x0F;
            } while (two_halfs++ < 1);
        }
        return buf.toString();
    }
    public static void testAES() throws NoSuchAlgorithmException {
//        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
//        keyGen.init(128);
//
//        logger.info("Key128b: " + keyGen.generateKey().toString());

        KeyGenerator keyGen2 = KeyGenerator.getInstance("AES");
        keyGen2.init(256);
        SecretKey key = keyGen2.generateKey();

        logger.info(byteToHex(key.getEncoded()));
        logger.info(Base64.encodeBase64String(key.getEncoded()));
        logger.info(java.util.Base64.getEncoder().encodeToString(key.getEncoded()));


    }

    public static String encryptRSA(String data, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encryptedBytes = cipher.doFinal(data.getBytes());
        return java.util.Base64.getEncoder().encodeToString(encryptedBytes);
    }

    // B8: Giải mã RSA
    public static String decryptRSA(String encryptedData, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decryptedBytes = cipher.doFinal(java.util.Base64.getDecoder().decode(encryptedData));
        return new String(decryptedBytes);
    }

    // B5: Tạo chữ ký số
    public String signData(String data, PrivateKey privateKey) throws Exception {
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(privateKey);
        signature.update(data.getBytes());
        return java.util.Base64.getEncoder().encodeToString(signature.sign());
    }
    public PublicKey getPublicKey(String publicKeyPEM) throws Exception {
        // Loại bỏ header và footer
        String publicKeyPEMFormatted = publicKeyPEM.replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");

        // Giải mã Base64 để lấy byte[]
        byte[] decodedKey = java.util.Base64.getDecoder().decode(publicKeyPEMFormatted);

        // Tạo đối tượng PublicKey từ byte[]
        X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decodedKey);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA"); // Sử dụng RSA hoặc thuật toán tương ứng
        return keyFactory.generatePublic(keySpec);
    }

    public PrivateKey getPrivateKey(String privateKeyPEM) throws Exception {
        // Loại bỏ header và footer
        String privateKeyPEMFormatted = privateKeyPEM.replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");

        // Giải mã Base64 để lấy byte[]
        byte[] decodedKey = java.util.Base64.getDecoder().decode(privateKeyPEMFormatted);

        // Kiểm tra nếu là định dạng PKCS#1, chuyển sang PKCS#8
        if (privateKeyPEM.contains("-----BEGIN RSA PRIVATE KEY-----")) {
            try (PEMParser pemParser = new PEMParser(new StringReader(privateKeyPEM))) {
                Object pemObject = pemParser.readObject();

                if (pemObject instanceof PEMKeyPair) {
                    PEMKeyPair pemKeyPair = (PEMKeyPair) pemObject;
                    PrivateKeyInfo privateKeyInfo = pemKeyPair.getPrivateKeyInfo();
                    byte[] pkcs8EncodedBytes = privateKeyInfo.getEncoded();
                    PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(pkcs8EncodedBytes);
                    KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                    return keyFactory.generatePrivate(keySpec);
                } else if (pemObject instanceof PrivateKeyInfo) {
                    // Handle if the object is already PrivateKeyInfo
                    PrivateKeyInfo privateKeyInfo = (PrivateKeyInfo) pemObject;
                    byte[] pkcs8EncodedBytes = privateKeyInfo.getEncoded();
                    PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(pkcs8EncodedBytes);
                    KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                    return keyFactory.generatePrivate(keySpec);
                } else {
                    throw new IllegalArgumentException("Unsupported PEM object: " + pemObject.getClass().getName());
                }
            }
        } else {
            // Nếu khóa đã ở định dạng PKCS#8
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decodedKey);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return keyFactory.generatePrivate(keySpec);
        }
    }
}
