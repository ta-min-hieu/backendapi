package com.ringme.superapp.api.common;

public class CacheKey {
    // Category



//    public static final String domain_api_mps_viettel = "http://10.225.6.72:9181/MPS/charge.html?";

//        public static final String SECRET_KEY = "f445849e456fd1062fd2d67f0b1e3b8e";
//
//    public static final String PublicKeyVT = "-----BEGIN PUBLIC KEY-----\n" +
//            "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAneLHiS0blNHvhFX3NqUO\n" +
//            "deLit+Vj4xiQ+bq74GyWt2QbnICZg3J3qMHOGAbfuJbfC7scLcd9B5ylMsVm8RSE\n" +
//            "+aidIFy1ba3UJNVevQ/ONrds1vmmWaZTpgz7Jj9KZuESSxrNNyArntnLJWiNIDF+\n" +
//            "DZ9iEkpsRQnRaL6bbQ2dOjYgJjdZ6HKTOFJym3bKS92cYGHuXpXkXn3fytr13Nle\n" +
//            "JJpIUiSG3Yd0ekSg/mMulAAO6yvru3or9htjrj5ubswqWuGEifboaGaIJTqSOhQG\n" +
//            "Q5wRgqCeTLM9y7ciiGqk70LCyQBevmR3QZyL0JrBXShkY69kClBOLPQCSbtDfetQ\n" +
//            "5GRhWNDhBqyMU5+wu/kP1C/QKCyuh9DotX0q323PWBBxw2PLjUCQCVObWPJl5DDn\n" +
//            "ZwUqfDU9WVnKP0kmnxL0Bi8/j7PjI02zxQp1mb1UHqjlkHAZoM5WMs4GANNekvxl\n" +
//            "IY+p7JDMMD0TdZCdI2FDiY1BdCEqSVxtgNbBp9himW+XCLWWdgn1lGWfXKv2Rbi4\n" +
//            "gWC/e+q93zphvh9EIDUpu459bLuztgQuY5ByYBS5pqnY4K2bVVSdrmGR0SCfb3Sf\n" +
//            "ygTOtibCs3f7GSNOZ+BEflFDAzJd/XZom1NVFNh97sEWP5ggqV4WV9TPLtHDsn+j\n" +
//            "Va6wxDSFVue6eITdJybE3MkCAwEAAQ==\n" +
//            "-----END PUBLIC KEY-----\n";
//    public static final String PublicKeyCP = "-----BEGIN PUBLIC KEY-----\n" +
//            "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAkbea027VWio2VOLSoEeH\n" +
//            "8/cgx2Sho3Yehk9IgEexRsJQP+gzPqhIPPZYQRH5bzN1utFup/jtu8A9yjwrttpE\n" +
//            "PZf+Uwvt5hk/AmgPlPYX5JL59gfRrcK6MGxNb9Ch4E6LBV31J7qeUxY1u7iP54gV\n" +
//            "ekxG7RKFQEhZch/SBEcIBam9WbzkzZC6Ed0uGEG5PR7un7XR6VpHYiAvnpSQVcKf\n" +
//            "ivQnzfowrOYWy2iocqaAKt8CjaRu9O1LQIJxZQFgwjX7z+Bifj5xklOg3gZh4cwf\n" +
//            "Q6H01dHkb3SzUOHMyk94KAkGAIPlP5+xb3xqrmNh5sPVlSgNMZ6ec7X9JuenAezD\n" +
//            "x5Wy55Ds7XJcCd0sN3vXCNJQ2/gnyZpzNiV+w/C7fmM7nihMXwfJN8z4oZlOTKca\n" +
//            "SkiMVCG9RBAHHk4f4Pa0gcOmvcuRn1LWEg5x/E7YNErzbpsfeT1/CNCkH7Z2nsnv\n" +
//            "Flhuj6P55/QfjvhWlqgmquBxeRUD+DaPCY/t/kcIjVeCZR6ecdQtVfgBsMDVKIH+\n" +
//            "k2ANOK9Je1HBFkh5DdkuBaMoaxp8pEaolrX/rRuxDzi+UiH8Eb4RNQhcIH/wsIi3\n" +
//            "iiPkXE4sm+Ehxr4W2XSUD0qJfslnSqOzMmdSHSms0dHV9AsWQ4olw+eRaQe4furc\n" +
//            "291l3o/jzqbXZLTfLSd0GIkCAwEAAQ==\n" +
//            "-----END PUBLIC KEY-----";
//    public static final String PrivateKeyCP = "-----BEGIN RSA PRIVATE KEY-----\n" +
//            "MIIJKgIBAAKCAgEAkbea027VWio2VOLSoEeH8/cgx2Sho3Yehk9IgEexRsJQP+gz\n" +
//            "PqhIPPZYQRH5bzN1utFup/jtu8A9yjwrttpEPZf+Uwvt5hk/AmgPlPYX5JL59gfR\n" +
//            "rcK6MGxNb9Ch4E6LBV31J7qeUxY1u7iP54gVekxG7RKFQEhZch/SBEcIBam9Wbzk\n" +
//            "zZC6Ed0uGEG5PR7un7XR6VpHYiAvnpSQVcKfivQnzfowrOYWy2iocqaAKt8CjaRu\n" +
//            "9O1LQIJxZQFgwjX7z+Bifj5xklOg3gZh4cwfQ6H01dHkb3SzUOHMyk94KAkGAIPl\n" +
//            "P5+xb3xqrmNh5sPVlSgNMZ6ec7X9JuenAezDx5Wy55Ds7XJcCd0sN3vXCNJQ2/gn\n" +
//            "yZpzNiV+w/C7fmM7nihMXwfJN8z4oZlOTKcaSkiMVCG9RBAHHk4f4Pa0gcOmvcuR\n" +
//            "n1LWEg5x/E7YNErzbpsfeT1/CNCkH7Z2nsnvFlhuj6P55/QfjvhWlqgmquBxeRUD\n" +
//            "+DaPCY/t/kcIjVeCZR6ecdQtVfgBsMDVKIH+k2ANOK9Je1HBFkh5DdkuBaMoaxp8\n" +
//            "pEaolrX/rRuxDzi+UiH8Eb4RNQhcIH/wsIi3iiPkXE4sm+Ehxr4W2XSUD0qJfsln\n" +
//            "SqOzMmdSHSms0dHV9AsWQ4olw+eRaQe4furc291l3o/jzqbXZLTfLSd0GIkCAwEA\n" +
//            "AQKCAgAs3wIRO579XeRPLW24p25JBP+WBvnzUQtDRqTHw8vmQy3dEA6/q6hbBWzV\n" +
//            "1MgfoxQMzDMsDG6Ak0kzvmWjsAC1itlpD1JZucp6Xjr2HvXqkAvi5DOAM2eMQ71w\n" +
//            "wikm3mjW5UD50/CvGza+sK23mWMrvtNUa5CW4/CPQRc18/2XaNaDDLTUTE3P9HEe\n" +
//            "TRbSqHTIv399QSycHdcsGQl9Lypb6qVbO0DD7TJ1vquoancrPHMX1NvKFkxG+CQc\n" +
//            "+1ilVWROdgU+ZNIqQhBWblaz5lx2QigXs8OJQsF5FZ8vaVtR0L2FaRguCGnmL8TW\n" +
//            "IIpkOkfJ34R4lCSs8wyab1kxMYxzsBM9M0d2SgNRVfAeBV9FiQCuS8qGi9k24c0b\n" +
//            "XjIT2DQuKqmhcDES7EPDKYksPLMJNGixlvmWP83q8VNjw70KE8yxBB2wWHFHfwoC\n" +
//            "fmCXNimKkxTesI99SuFE4p/QEaQIwOxWw9W0ggh1Ppm1J1o1eXENtrf8oWaE64Cs\n" +
//            "SSc+6iZksV/Ae9ug6viq/4lwOl8zeRm9LEmx/+vNBR6t/Bfsx2desBSi0yB0nJqy\n" +
//            "gTexFJwUJNw7a9txxs09sQ780tZ86rSJFJmKMnzl/SVrW149usVZXyvMDclIQlPT\n" +
//            "a1uFcMDN/1E0nUcxXGVDVlK/Sa/fWjXnvG3EitsI1pysH7aElQKCAQEA3oPl/C+3\n" +
//            "kHVCSuaXEQTxjAujLt5pVheA1YCZW5AbM5Wo9bVSJ/wn8TV1gPpcxT8iUh06J58M\n" +
//            "qHLJnXfambmUuNpn5JLGYpjs8lKwTuditkO4xzwQvz4f2a/5NCZD5YALmOH2FKi5\n" +
//            "8a13yzdbq7sIWJkvQJUGVfo3eCVKgyr8LWw4GAg4rCHyHWkzwmQk3iEqkxQqCUkz\n" +
//            "iTYb7H4AdZwjEr/uMzyxLSQi/GMETikbpXO1XJFLj2O+LS0ZOgwD6QtvDtGIUKmX\n" +
//            "Mu8Tz32zxPkDPAnC2N6ah/lZ1dCdh/pOgdTAeoevPKe9n35pP//S3EEa8OMrEyQC\n" +
//            "DS2wObN5LmrEqwKCAQEAp6UqUb17eucUYIPPW+YveXCTd36mTBln+HpQcbVtYacr\n" +
//            "vveO2Vm2x1fc3Afno3RBRtJGPWkoYV/N+5vli4MQ2sMkIMfDLoCoB53WcO075goo\n" +
//            "uOn4JcjicJXAChMgotmXuCpOYpiHlUO8PD5MsZx5oBRgT5XIUM4t2Dx+0byCMNtL\n" +
//            "DfbFqaKTOboq+ARoEju9DUv9VTKzTtf3Fmf6kSYgOQFX6FYs3v88Q7y2p/r6ITlg\n" +
//            "VvMZMXHV93iyojHgv9nGjvJ7ydMNQVuaSLvsc/pGDZ9oQuwS162kaWtndsi28BN7\n" +
//            "5OX0sP9Xj5Kg2XEH8XFvbt+BuBJN2sGLXDZcp9sPmwKCAQEAyUcieJZpQ6DuEHa5\n" +
//            "W8nO/VFhkPna6udjwL0M/AhEssrEBU65PDYZo1UqLztJQ5syXnjVrBVxC8aZnXlX\n" +
//            "Igr+/p+Brv8duP6AB0rI9PbVEe38bSxmMbfuc6l8kLG0ZRsIYoizYkilunmhjQ9M\n" +
//            "OvF6QTp/xbmH+6nVFzcUScZOSoBD1WlKalpiejw5d7PCrbPuoRByXef7WDi71Za8\n" +
//            "r6ZHC6TVwT87PYwcoZSnxlPlECq0eUFsyg39bzwGP72yo9GV6h+bYOunO4mLr/sS\n" +
//            "7DAbvulNeYMS4cCqhICqnt/KuCJM4glueD17h5R/fEba5CV4S0ISKsQ9ntIfQHKa\n" +
//            "QWSO9QKCAQEAoyaWPN6O4Vkp95PPpbwqz6DDozNaXA0NpkBDMaZDQRoT9NGv787j\n" +
//            "lrTneCspP2XQcUAKo5FHfxxhtlBN4Kw5Ju1qp4xBY2xKGr99BoGaHZIdd3gby4no\n" +
//            "9XCHaEadKF9izBRAHKwcpyM4ediXgvKpWyT5Zfp67Ej7TMnzEeLHQQzpyjkyvJg/\n" +
//            "d5q6XozLS5NftSUS8mtZHY4IJYIj1EaqbU/lYXMcUBlNaQ6rJGeYLeVM4NHM3tXO\n" +
//            "Sfzou/iWpZ8nIc7SseP3rnebetWIlIYozvEn4pkk7UlMDFw+YNeNUa9kj6tLq0WU\n" +
//            "zWEBsRvTgyHGNLzH3X/SzOY23hL5sVH7qQKCAQEAkSremzVBKv0ybJSOKanFj77l\n" +
//            "Q+9bcduxgTmBCfg+xxJ5oZTm6mKP48ANGmGzp19fWxnhMEPStKnCMkcfqKBRmx9u\n" +
//            "uAN4WJGtPWWQGjO/FLcIB6mzFhsxMeOIlt5SpdQjY7noEMPgJp3ErtQRo3IXCot7\n" +
//            "jNIOBWatVnoudv08fO47cYDhRFf1bIb3RxM+zNhA8kuqODNQ11en7s9jgRk5eUDM\n" +
//            "/v26yUijICHaIe6aj3tcW3uffgLgj8MoNz8TNLsUcjxb74pbRuXuqyhSylJD7JG5\n" +
//            "UNe3D6qC0gDuBQALob3x9+t6KxqCUA/c3M+tf92Vk9zsTsup1Wo5sfPuc3kifg==\n" +
//            "-----END RSA PRIVATE KEY-----\n";

    public static final String KEY = "MyLumitel2024Ringme@123456789101"; //32 ký tự để mã hóa AES256

    public static final Integer STATUS_CODE_PROCESSING = 101;
    public static final Integer STATUS_CODE_SUCCESS = 200;
    public static final Integer STATUS_CODE_ERROR = 404;

    public static final String STATUS_TEXT_PROCESSING = "Processing!";
    public static final String STATUS_TEXT_SUCCESS = "Success!";
    public static final String STATUS_TEXT_ERROR = "Error!";


    //RESPONSE GET OTP
    public static final String RESPONSE_CODE_SUCCESSFUL = "01";
    public static final String  REQUEST_PAYMENT_WITH_OTP = "1";

    public static final int  PAYMENT_BY_LUMICASH = 0;
    public static final int  PAYMENT_BY_MPS = 1;

    public static final int  TYPE_PAYMENT_OR_REGISTER = 1;
    public static final int  TYPE_EXTENSION = 2;
    public static final int  TYPE_CANCEL_SERVICE = 3;



}
