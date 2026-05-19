package com.examcontest.qpc.config;



import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    private static final String PORTAL_A_PUBLIC_KEY_PEM =
            """
            -----BEGIN RSA PUBLIC KEY-----
MIIBCgKCAQEAwY6w1v9gaCLSAAnC5fAuM4gqiDV05zyoT5qBGTyu8MfxJSPOtAdU
TFD7+AGvjtX4TyBHV+k47OaRdQZBZ15M1PEY7uYF2feDJsBcLDfKEMHZli9sDjmH
hEiEWi4Lep+qoDeobLrlom0MXxxvDu3loGpZna7QwZT84Fh3FvFONxhgYHhoTmdu
5WMMPjrTpvX0iFq1iIzCGLKQa51aUFbt7lSbxcJOvnP95ftsisy9AEEhZb/iZSxn
HITuSWLctm4FXBNWFa0iOCMiDV3MFlF6a1UnLGcehfIP6lvRw2HWFa40L7/aKcrK
6gWd7IzF21RCvTMusCR4Xpke5utsZAH5cwIDAQAB
-----END RSA PUBLIC KEY-----
            """;

    @Bean
    public PublicKey portalAPublicKey() throws Exception {
        String publicKeyPEM = PORTAL_A_PUBLIC_KEY_PEM
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace("-----BEGIN RSA PUBLIC KEY-----", "")
                .replace("-----END RSA PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] encoded = Base64.getDecoder().decode(publicKeyPEM);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA");

        try {
            // First try X.509 (BEGIN PUBLIC KEY) format
            X509EncodedKeySpec x509Spec = new X509EncodedKeySpec(encoded);
            return keyFactory.generatePublic(x509Spec);
        } catch (InvalidKeySpecException ex) {
            // Fallback: treat as PKCS#1 (BEGIN RSA PUBLIC KEY) and decode modulus/exponent manually
            RSAPublicKeySpec pkcs1Spec = decodePkcs1PublicKey(encoded);
            return keyFactory.generatePublic(pkcs1Spec);
        }
    }

    private static RSAPublicKeySpec decodePkcs1PublicKey(byte[] keyBytes) throws IOException {
        ByteArrayInputStream in = new ByteArrayInputStream(keyBytes);

        // Expect SEQUENCE
        if (readByte(in) != 0x30) {
            throw new IOException("Invalid PKCS#1 public key: expected SEQUENCE");
        }
        int seqLen = readLength(in);
        byte[] seqBytes = in.readNBytes(seqLen);
        if (seqBytes.length != seqLen) {
            throw new IOException("Truncated PKCS#1 public key");
        }

        ByteArrayInputStream seqIn = new ByteArrayInputStream(seqBytes);
        BigInteger modulus = readInteger(seqIn);
        BigInteger exponent = readInteger(seqIn);

        return new RSAPublicKeySpec(modulus, exponent);
    }

    private static int readByte(InputStream in) throws IOException {
        int b = in.read();
        if (b == -1) {
            throw new IOException("Unexpected end of input");
        }
        return b;
    }

    private static int readLength(InputStream in) throws IOException {
        int first = readByte(in);
        if ((first & 0x80) == 0) {
            // short form length
            return first;
        }
        int numBytes = first & 0x7F;
        int length = 0;
        for (int i = 0; i < numBytes; i++) {
            int next = readByte(in);
            length = (length << 8) | next;
        }
        return length;
    }

    private static BigInteger readInteger(InputStream in) throws IOException {
        if (readByte(in) != 0x02) {
            throw new IOException("Invalid PKCS#1 public key: expected INTEGER");
        }
        int len = readLength(in);
        byte[] value = in.readNBytes(len);
        if (value.length != len) {
            throw new IOException("Truncated INTEGER in PKCS#1 public key");
        }
        return new BigInteger(1, value);
    }
}




//Rahul kumar: Bearer eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiUmFodWwgS3VtYXIiLCJlbWFpbCI6InJhaHVsLmt1bWFyQG5pYy5pbiIsInVybiI6IlVSTjoyMDI0VVBTQzEwMTAyMjM4IiwiZXhhbSI6IlVQU0MiLCJleGFtX3llYXIiOjIwMjQsImV4YW1fc3RhZ2UiOiJQUkVMSU1TIiwiZXhhbV9pZGVudGlmaWVyIjoiVVBTQy0yMDI0IiwiZXhhbV9kYXRlIjoxNzcxODIxOTA0ODY2LCJhcHBsaWNhdGlvbl9udW1iZXIiOiJBUFBOLVVQU0MtMjAyNC0wMDEiLCJyb2xsX251bWJlciI6IlJPTEwtMTAwMSIsInBob25lX251bWJlciI6Ijk4NzY1NDMyMTAiLCJpc19yZWdpc3RlcmVkIjp0cnVlLCJjb250ZXN0X2VsaWdpYmxlIjp0cnVlLCJpYXQiOjE3NzE4MjIwNjEsImV4cCI6MTgwMzM1ODA2MSwianRpIjoiMzNjMzYzM2ItNzE3Mi00ZDJjLWExOTItNmU3MWMyODRkNjE1In0.JsyIbhVg_nnftmBCQBatPFTh48UGMs40ZJf2fG7JGloP8T5r8eWI3Fvooz9GRE3OD2BZDjK32u64N5dOeTG9PcbwnQwI_jBVJBHlIbSBThsAY0YAHiCUSUPTCh8YzuZgG3pscKB1UP_kTUZhR1Ti-vUBreX1Jteb9vzaHWxMVJd6W41C7kjkes9asWXbugkilgoKG1-XYwzvxJkUUJPJEuh5fS1b2RMPWdJHioy3xrQGFxbeAC-BYU3b8xER3BFZQ4pwIhn3TMCEYoyrNnpqof4bAw0fIabUWWW9aRJnOFPrGSqI5tJ5xiaKtF8myNum0pj7F18kwPx3S-WXhOW85Q

//neha verma :  "jwt": "eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJOSUMiLCJhdWQiOlsidXBzYy1xbi1jb250ZXN0LXBvcnRhbCJdLCJuYW1lIjoiTmVoYSBWZXJtYSIsImVtYWlsIjoibmVoYS52ZXJtYUBuaWMuaW4iLCJ1cm4iOiJVUk46MjAyNE5FRVQxMDIwMjM0MSIsImV4YW0iOiJVUFNDIiwiZXhhbV95ZWFyIjoyMDI0LCJleGFtX3N0YWdlIjoiUVVBTElGSUNBVElPTiIsImV4YW1faWRlbnRpZmllciI6IlVQU0MtMjAyNCIsImV4YW1fZGF0ZSI6MTc3MTgyMTkwNDg2NiwiYXBwbGljYXRpb25fbnVtYmVyIjoiQVBQTi1VUFNDLTIwMjQtMDA0Iiwicm9sbF9udW1iZXIiOiJST0xMLTEwMDQiLCJwaG9uZV9udW1iZXIiOiI5ODc2NTQzMjEzIiwiaXNfcmVnaXN0ZXJlZCI6dHJ1ZSwiY29udGVzdF9lbGlnaWJsZSI6dHJ1ZSwiaWF0IjoxNzcxODIyMjI3LCJleHAiOjE4MDMzNTgyMjcsImp0aSI6ImVhZjdjN2VmLTcxMzItNDI1OC04MTlmLWIyNjAxYzk3ZDBlZSJ9.CVMu-V0AcfkTWtxgpZbioRVjCZhybbtiVmPuyTOO4qy-gNz8fCJNqF0dv1JtZ49h6Ex_1uMl5fKZL7WaHY3EI5VcpqW4GJ5jrvtvpGXfhaQaRgQBQKRojNbtvqJqO3aIyIpuB-NSpWVhb24fkpmc3tr8pjqyo9CIDQ3OlErRRJsr7R9u5uOsIkhpi_6MeEnQFrRzYxB3WBx7XvStNBseZWNGyxATgNpgcrxKGE7c6lj4hrA-bNhKlpvfmBvXYQGNLY3myJLmbWPg2kvBVbxZz6lzEYTsDLKp3YOUJHtAiPXRZiQqB7b8fZCXotVA0Vzj_u1cBu96pobL9YK9XRZE0g",