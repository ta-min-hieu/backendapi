/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.ringme.superapp.web.common;

import com.ringme.superapp.api.utils.RSAEncryptUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bouncycastle.crypto.AsymmetricBlockCipher;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.crypto.encodings.PKCS1Encoding;
import org.bouncycastle.crypto.engines.RSAEngine;
import org.bouncycastle.crypto.params.RSAKeyParameters;
import org.bouncycastle.crypto.params.RSAPrivateCrtKeyParameters;
import org.bouncycastle.util.encoders.Base64;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.bind.DatatypeConverter;
import java.io.*;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.*;
import java.security.spec.RSAPrivateCrtKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class EncryptUtil {

    private static final String PREFIX = "[MPS_ENCRYPT_UTIL]";

    private static Logger logger = LogManager.getLogger(EncryptUtil.class);
    private static ClassLoader classLoader = EncryptUtil.class.getClassLoader();

    private static String AESKeyGen() throws NoSuchAlgorithmException {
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

    private static String byteToHex(byte[] data) {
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

    private static byte[] hexToBytes(String hex) {
        return hexToBytes(hex.toCharArray());
    }

    private static String encryptAES(String data, String key) throws Exception {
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

    private static RSAKeyParameters getBCPublicKeyFromString(String strPublicKey) {
        try {
            PublicKey prvKey = RSAEncryptUtil.getPublicKeyFromString(strPublicKey);
            KeyFactory keyFac = KeyFactory.getInstance("RSA");
            RSAPublicKeySpec pkSpec = keyFac.getKeySpec(prvKey, RSAPublicKeySpec.class);
            RSAKeyParameters pub = new RSAKeyParameters(false, pkSpec.getModulus(), pkSpec.getPublicExponent());
            return pub;
        } catch (Exception e) {
            logger.info("Exception : " + e);
            return null;
        }
    }

    private static String encryptRSA(String toEncrypt, String strPublicKey) {
        RSAKeyParameters rsaPbKey = getBCPublicKeyFromString(strPublicKey);
        if (rsaPbKey == null) {
            logger.info("RSAPublicKey == null");
            return null;
        }
        try {
            AsymmetricBlockCipher theEngine = new RSAEngine();
            theEngine = new PKCS1Encoding(theEngine);
            theEngine.init(true, rsaPbKey);
            return new String(Base64.encode(theEngine.processBlock(toEncrypt.getBytes(), 0, toEncrypt.getBytes().length)));
        } catch (InvalidCipherTextException ex) {
            logger.error("encryptRSA error ", ex);
        }
        return null;
    }

    private static String createMsgSignature(String data, String strPrivateKey) {
        String encryptData = "";
        try {
            PrivateKey privateKey = RSAEncryptUtil.getPrivateKeyFromString(strPrivateKey);
            Signature s = Signature.getInstance("SHA1withRSA");
            s.initSign(privateKey);
            s.update(data.getBytes());
            byte[] signature = s.sign();
            encryptData = new String(Base64.encode(signature));                             //Encrypt data
        } catch (Exception e) {
            logger.error("createMsgSignature", e);
        }
        return encryptData;
    }

    private static boolean verifyMsgSignature(String encodeText, String strPublicKey, String input) {

        try {
            PublicKey publicKey = RSAEncryptUtil.getPublicKeyFromString(strPublicKey);
            byte[] base64Bytes = Base64.decode(encodeText);                                 // decode base64
            Signature sig = Signature.getInstance("SHA1WithRSA");
            sig.initVerify(publicKey);
            sig.update(input.getBytes());

            return sig.verify(base64Bytes);
        } catch (Exception e) {
            logger.error("verifyMsgSignature", e);
        }
        return false;
    }

    private static final Map<String, String> KEY_MPS = new HashMap<String, String>();

    private static String getKeyFile(File file) {
        String value = KEY_MPS.get(file.getAbsolutePath());
        if (value != null) {
            return value;
        }

//        File file = new File(filePath);
        StringBuilder contents = new StringBuilder();
        BufferedReader reader = null;

        try {
            reader = new BufferedReader(new FileReader(file));
            String text = null;
            while ((text = reader.readLine()) != null) {
                contents.append(text)
                        .append(System.getProperty(
                                "line.separator"));
            }
        } catch (IOException e) {
            logger.error("getKeyFile", e);
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                logger.error("getKeyFile", e);
            }

            value = contents.toString();
            if (!value.isEmpty()) {
                KEY_MPS.put(file.getAbsolutePath(), value);
            }
        }

        return value;
    }

    private static String decryptRSA(String toDecrypt, String strPrivateKey) {

        RSAPrivateCrtKeyParameters rsaPrKey = getBCPrivateKeyFromString(strPrivateKey);
        if (rsaPrKey == null) {
            logger.info("RSAPrivateKey == null");
            return null;
        }

        try {
            AsymmetricBlockCipher theEngine = new RSAEngine();
            theEngine = new PKCS1Encoding(theEngine);
            theEngine.init(false, rsaPrKey);
            return new String(theEngine.processBlock(Base64.decode(toDecrypt), 0, Base64.decode(toDecrypt).length));
        } catch (Exception ex) {
            logger.error("decryptRSA", ex);
        }
        return null;
    }

    private static RSAPrivateCrtKeyParameters getBCPrivateKeyFromString(String strPrivateKey) {
        try {
            PrivateKey prvKey = RSAEncryptUtil.getPrivateKeyFromString(strPrivateKey);
            KeyFactory keyFac = KeyFactory.getInstance("RSA");
            RSAPrivateCrtKeySpec pkSpec = keyFac.getKeySpec(prvKey, RSAPrivateCrtKeySpec.class);
            RSAPrivateCrtKeyParameters priv = new RSAPrivateCrtKeyParameters(pkSpec.getModulus(),
                    pkSpec.getPublicExponent(), pkSpec.getPrivateExponent(), pkSpec.getPrimeP(),
                    pkSpec.getPrimeQ(), pkSpec.getPrimeExponentP(), pkSpec.getPrimeExponentQ(),
                    pkSpec.getCrtCoefficient());
            return priv;
        } catch (Exception e) {
            return null;
        }
    }

    private static String decryptAES(String dataEncrypt, String key) throws Exception {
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

//    public static String makeMpsRequestUrl(String pro, String service, String subService
//            , String cmd, String url, String keyFolder, Map<String, String> params) {
//        try {
//            logger.info("Folder: " + keyFolder);
//            logger.info("START MAKE URL: " + classLoader.getResource(keyFolder + "/PublicKeyVT.pem").getFile());
//            String url_wap_mobile = url;
//
//            String publicKeyViettel = getKeyFile(classLoader.getResource(keyFolder + "/PublicKeyVT.pem").getFile());
//            logger.info("=====> DEBUG: " + publicKeyViettel);
//            String privateKeyCP = getKeyFile(classLoader.getResource(keyFolder + "/PrivateKeyCP.pem").getFile());
//            String publicKeyCP = getKeyFile(classLoader.getResource(keyFolder + "/PublicKeyCP.pem").getFile());

//            String keyAES = AESKeyGen();
//            StringBuffer input = new StringBuffer("");
//            int i = 0;
//            for (Map.Entry<String, String> entry : params.entrySet()) {
//                String key = entry.getKey();
//                String value = entry.getValue();
//                if (i > 0) {
//                    input.append("&");
//                }
//                input.append(key).append("=").append(value);
//                i++;
//            }

//            logger.info(PREFIX + "==============>>>>> BUILD DATA TO SEND TO MPS<<===============");
//            logger.info(PREFIX + "step 1: data input  -------->" + input);
//
//            String input_with_key_AES = "value=" + encryptAES(input.toString(), keyAES) + "&key=" + keyAES;
//            logger.info(PREFIX + "step 2: decode AES for input ------->" + input_with_key_AES);
//
//            String data_encrypted_RSA = (encryptRSA(input_with_key_AES, publicKeyViettel));
//            logger.info(PREFIX + "step 3: input add RSA for input --->" + data_encrypted_RSA);
//
//            String signature = URLEncoder.encode(createMsgSignature(data_encrypted_RSA, privateKeyCP));
//            logger.info(PREFIX + "step 4: create signature for authentication ---> " + signature);
//
//            boolean kq = verifyMsgSignature(URLDecoder.decode(signature), publicKeyCP, data_encrypted_RSA);
//            logger.info(PREFIX + "step 5: authentication signature ----------> " + kq);
//
//            String url_request = url_wap_mobile + "PRO=" + pro + "&SER=" + service + "&SUB=" + subService + "&CMD="
//                    + cmd + "&DATA=" + URLEncoder.encode(data_encrypted_RSA) + "&SIG=" + signature;
//            logger.info(PREFIX + "step 6. url send mps: " + url_request);
//            return url_request;
//        } catch (Exception ex) {
//            logger.info(PREFIX + ex.getMessage());
//        }
//
//        return null;
//    }

//    private static String getKeyFileAsResource(String resourceName) {
//        InputStream in = classLoader.getResourceAsStream(resourceName);
//
//        logger.info("DEBUG_2|" + classLoader.getResource(resourceName));
//
//        InputStreamReader inputStreamReader = new InputStreamReader(in);
//
//        try (BufferedReader reader = new BufferedReader(inputStreamReader)) {
//
//            StringBuffer sb = new StringBuffer();
//            String str;
//            while ((str = reader.readLine()) != null) {
//                sb.append(str);
//            }
//            return sb.toString();
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//        return "";
//    }

//    public static String decodeMpsResponse(String strTemp, String subServiceName, String mpsPathKey) throws Exception {
//        //String dir = GlobalConfig.get("mps_key") + subServiceName + "/";
//        //String dir = "D:\\TUANNH21\\WORK\\11.Thang11\\MPS LAO\\MOCHA_KEY\\";
//        String dir = mpsPathKey + subServiceName + "/";
//        logger.info(PREFIX + "======> check key at folder :" + dir);
//        String publicKeyViettel = getKeyFile(dir + "PublicKeyVT.pem");
//        String privateKeyCP = getKeyFile(dir + "PrivateKeyCP.pem");
//        logger.info(PREFIX + "================>>>DECODE DATA RETURN FROM MPS<<===============");
//
//        String[] s = strTemp.split("&");
//
//        String dataN = s[0].substring(5);
//        String sigN = s[1].substring(4);
//
//        logger.info(PREFIX + "step add: sigN = " + sigN);
//        boolean verify_return = verifyMsgSignature(URLDecoder.decode(sigN), publicKeyViettel, dataN);
//        logger.info(PREFIX + "step 7: data receive from mps dataN = -----> " + dataN);
//        logger.info(PREFIX + "step 8: check signuature ---------> " + verify_return);
//        String data_decrypt_RSAN = decryptRSA(dataN, privateKeyCP);
//        String value_return = data_decrypt_RSAN.split("&")[0].substring(6);
//        String key_return = data_decrypt_RSAN.split("&")[1].substring(4);
//        String data_complete = decryptAES(value_return, key_return);
//        return data_complete;
//    }


    public static String analyseCodeReturn(String input, String fromMethod) {
        logger.info("RESPONSE DATA: " + input);
        String value = "1|unknown";
        String[] a = input.split("&");
        for (String a1 : a) {
            if (a1.split("=")[0].equals("RES")) {
                String key = a1.split("=")[1];
                logger.info("Analyse response_code: " + a1 + " ==>  " + StaticCode.getdiscription(key));
                value = key + "|" + StaticCode.getdiscription(key);
                break;
            }
        }
        return value;
    }

    public static Map<String, String> analyseCodeReturnV2(String input) {
//        logger.info("RESPONSE DATA: " + input);
        Map<String, String> rs = new HashMap<>();
        String[] a = input.split("&");
        for (String a1 : a) {
            rs.put(a1.split("=")[0], a1.split("=")[1]);
        }
        return rs;
    }

//    public static void main(String[] args) {
//        try {
//            EncryptUtil.decodeMpsResponse("cjNfaqHA9LVaK3aMiT/ABP/Q7joEyVQlVpURlXSW6v6bMwgRhZIu4jNxNY80gTGRPRkQx8Mztq/fwVPDEcMVNuSV2mquQdurX0MqEsU8Wr2ziHeUCOt1S2DzFIlHAQt0/6Gx20487yoe+xg30ra/rVWHPf5SzED67rEAxrnFB3XLs9kgmG45XVq8Ba5fSFaP1XGiVaU1HQVQUB6tkFK3LAPO5L+mSrqAeEZGFZE5wf8nVccasVK4Pxm1bIfeBU5IlbO6WcH8iQSbW7+BOXMX9UWTeOMAMbRXbAqPfxlb3yZQ4KXpGq6mCRSYJ9tWStoF7bIUGZAcHEDkFHAkEFe2WQp5atmD3B9cXBA1aaLbb/poJA2i9xyVrBMhaBMZEniUiumJgxC6jGXAwp/l0yWOLLgCUeWld5zVx2nurVviL9COETCfsL5uJ8XC9LpBlKupeMSWP/X06lvqfnwOQQlRT6v+0YYWzTPWTj6cO3OpyCJ+U/mEJSPyZL5gp+mHOAkxutPH6RaXuJbLaVTXXZv0yLI7Icw6uXpBqWH9XCJWbFtJ9llDCSXknsCxWD+k+cEo71n/QCrkzCxe8lotTBuXXqbsuhLjseBSL9dwkc+LgEpA+nfeAUT+ACf/NCN1bsF5crPqYpBzIlEopDXH6axElpW7iHPRqrmM01ZGp7BEbg8=&SIG=NcednDvY99zr633LAh%2F7NrNy%2B6dYrLsZx%2FMDl%2BdlmKeE3wWpbuKukFmrNYdGGx3qocjMgVbjatKO0nzaotVRt0mBGaxC3qajFur6rpmC8Gqv14G84meWgmPMTeMtUQlOBWYnXWf2tlki3yl6KP6cnJO3ynCxJXCKEuETReT46V4Kvv61zrJjZ4EFOhnY%2Bico4%2Fbh2MbfL1zl9cfTCZVF86xi4AbL0WU%2FevKHbSl7G5Hmd6TlxSS6MS%2FLcbHxHPlz%2FzpCbu1P2CBjOWlL8k1ab3UP0d86X0h19Xn0tVDyrtITlh2odBsM3jAL2%2FkRAJGFBUgxhRN9AQKSodgiF3kqNKFHt6O9FCSUJVoim1NQywOZnGfr7im4K7hZ67ac0N8b9Gcin21y1YMMhn1cC8XIz2jXwI1ud1JWLTDyCiniRAHJYD%2FcdeKIYCwtkLKC1QeR09gMu4OVCtFY9uisGUW2Lp%2FTEs2RSN%2BPNtlM6zr9ySUhhHpdBoly5E5uXPu6VJ6OM%2BVMv7XwKSEhNrllNrf%2BSM%2FW7Rha5ZSVpZwp5wlOEHNDHDzHnkobBNQXQmDLoe5nigEp3uEqcx6QrOkJ1iVSdUeAC9wBBuq868AEyexGjcuu8x9c1ydLFLHgwqF7VB%2Bmu40ut8M%2BldoAI8FPYUPSYnJch971DKmB%2BO5C4H2l5lo%3D", "", "");
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }

    public static String makeMpsRequestUrl(String fronFunc, String proCode, String service, String subService, String cmd, String otpUrl, String opPublicKey, String cpPrivateKey, String cpPublicKey, Map<String, String> params) {

        try {
//            String publicKeyOP = getKeyFile(classLoader.getResource(opPublicKey).getFile());
            String publicKeyOP = opPublicKey;
//            logger.info("PUBLIC KEY: " + publicKeyOP);
//            String publicKeyOP = getKeyFile(classLoader.getResource(opPublicKey).getFile());
//            logger.info("Operator PublicKey:" + publicKeyOP);
            String privateKeyCP = cpPrivateKey;
//            logger.info("CP PrivateKey:" + privateKeyCP);
            String publicKeyCP = cpPublicKey;
//            logger.info("CP PublicKey:" + publicKeyCP);

            String keyAES = AESKeyGen();
            StringBuffer input = new StringBuffer("");
            int i = 0;
            for (Map.Entry<String, String> entry : params.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                if (i > 0) {
                    input.append("&");
                }
                input.append(key).append("=").append(value);
                i++;
            }

            //logger.info(PREFIX + " ==============>>>>> BUILD DATA TO SEND TO MPS<<===============");
            logger.info( "[{}] REQUEST PARAMS:   {}", fronFunc, input.toString());

            String input_with_key_AES = "value=" + encryptAES(input.toString(), keyAES) + "&key=" + keyAES;
            //logger.info(PREFIX + " Step 2: decode AES for input -------> " + input_with_key_AES);

            String data_encrypted_RSA = (encryptRSA(input_with_key_AES, publicKeyOP));
            //logger.info(PREFIX + " Step 3: input add RSA for input ---> " + data_encrypted_RSA);

            String signature = URLEncoder.encode(createMsgSignature(data_encrypted_RSA, privateKeyCP));
            //logger.info(PREFIX + " Step 4: create signature for authentication ---> " + signature);

            boolean kq = verifyMsgSignature(URLDecoder.decode(signature), publicKeyCP, data_encrypted_RSA);
            //logger.info(PREFIX + " Step 5: authentication signature ----------> " + kq);

            String url_request = otpUrl + "PRO=" + proCode + "&SER=" + service + "&SUB=" + subService + "&CMD="
                    + cmd + "&DATA=" + URLEncoder.encode(data_encrypted_RSA) + "&SIG=" + signature;
            logger.info("REQUEST URL: " + url_request);

            return url_request;
        } catch (Exception ex) {
            logger.error("makeMpsRequestUrl" + "|proCode|" + proCode + "|service|" + service + "|subService|" + subService + "|otpUrl|" + otpUrl + "|opPublicKey|"
            + opPublicKey + "|cpPrivateKey|" + cpPrivateKey + "|cpPublicKey|" + cpPublicKey + "|params|" + params.toString(),ex);
        }
        return "";
    }

    public static String decodeMpsResponse(String response, String sub, String opPublicKey, String cpPrivateKey) throws Exception {

        String publicKeyViettel = opPublicKey;
        String privateKeyCP = cpPrivateKey;

        //logger.info(PREFIX + " ================>>>DECODE DATA RETURN FROM MPS<<===============");

        String[] s = response.split("&");

        String dataN = s[0].substring(5);
        String sigN = s[1].substring(4);

//        logger.info(PREFIX + " step 7 add: sigN = " + sigN);
        boolean verify_return = verifyMsgSignature(URLDecoder.decode(sigN), publicKeyViettel, dataN);
//        logger.info(PREFIX + "step 8: data receive from mps dataN = -----> " + dataN);
//        logger.info(PREFIX + "step 9: check signuature ---------> " + verify_return);
        String data_decrypt_RSAN = decryptRSA(dataN, privateKeyCP);
        String value_return = data_decrypt_RSAN.split("&")[0].substring(6);
        String key_return = data_decrypt_RSAN.split("&")[1].substring(4);
        String data_complete = decryptAES(value_return, key_return);
        return data_complete;
    }
    public static String getResourceFileAsString(String fileName) {
        InputStream is = getResourceFileAsInputStream(fileName);
        if (is != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            return (String)reader.lines().collect(Collectors.joining(System.lineSeparator()));
        } else {
            throw new RuntimeException("resource not found");
        }
    }

    public static InputStream getResourceFileAsInputStream(String fileName) {
        ClassLoader classLoader = EncryptUtil.classLoader;
        return classLoader.getResourceAsStream(fileName);
    }
}
