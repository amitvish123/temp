package com.examcontest.qpc.config;

import org.bouncycastle.asn1.pkcs.RSAPublicKey;
import org.bouncycastle.util.io.pem.PemObject;
import org.bouncycastle.util.io.pem.PemReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.StringReader;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig2 {

    @Bean("portalAPublicKey2")
    public PublicKey portalAPublicKey2() throws Exception {

        String fullPem = """
                -----BEGIN RSA PUBLIC KEY-----
                MIIBCgKCAQEAwY6w1v9gaCLSAAnC5fAuM4gqiDV05zyoT5qBGTyu8MfxJSPOtAdU
                TFD7+AGvjtX4TyBHV+k47OaRdQZBZ15M1PEY7uYF2feDJsBcLDfKEMHZli9sDjmH
                hEiEWi4Lep+qoDeobLrlom0MXxxvDu3loGpZna7QwZT84Fh3FvFONxhgYHhoTmdu
                5WMMPjrTpvX0iFq1iIzCGLKQa51aUFbt7lSbxcJOvnP95ftsisy9AEEhZb/iZSxn
                HITuSWLctm4FXBNWFa0iOCMiDV3MFlF6a1UnLGcehfIP6lvRw2HWFa40L7/aKcrK
                6gWd7IzF21RCvTMusCR4Xpke5utsZAH5cwIDAQAB
                -----END RSA PUBLIC KEY-----
                """;

        try (PemReader pemReader = new PemReader(new StringReader(fullPem))) {
            PemObject pemObject = pemReader.readPemObject();
            RSAPublicKey rsaPublicKey = RSAPublicKey.getInstance(pemObject.getContent());
            RSAPublicKeySpec spec = new RSAPublicKeySpec(
                    rsaPublicKey.getModulus(),
                    rsaPublicKey.getPublicExponent()
            );
            return KeyFactory.getInstance("RSA").generatePublic(spec);
        }
    }
}