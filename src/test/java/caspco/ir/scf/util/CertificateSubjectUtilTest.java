package caspco.ir.scf.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CertificateSubjectUtilTest {

    /**
     * PKI Silver CA stamp cert: CN=NOVIN CHOB VA SANAT ARIYA [Stamp],
     * subject SERIALNUMBER (OID 2.5.4.5) = 14006529759.
     */
    private static final String STAMP_CERTIFICATE =
            "MIIEtDCCA5ygAwIBAgIPMg3fexXc6IapLapNZbVPMA0GCSqGSIb3DQEBCwUAMIGb"
                    + "MQswCQYDVQQGEwJJUjEYMBYGA1UEChMPTm9uLUdvdmVybWVudGFsMQ8wDQYDVQQL"
                    + "EwZQS0kgQ28xLzAtBgNVBAsTJlBLSSBJbnRlcm1lZGlhdGUgQ2VydGlmaWNhdGUg"
                    + "QXV0aG9yaXR5MTAwLgYDVQQDEydQS0kgUHJpdmF0ZSBJbnRlcm1lZGlhdGUgU2ls"
                    + "dmVyIENBIC0gRzMwHhcNMjUxMTEyMDgzNTU0WhcNMjcxMTEyMDgzNTU0WjCBtDEL"
                    + "MAkGA1UEBhMCSVIxGTAXBgNVBAoMEE5vbi1Hb3Zlcm5tZW50YWwxLDAqBgNVBAsM"
                    + "I9mG2YjZitmGINqG2YjYqCDZiNi12YbYudiqINii2LHZitinMRQwEgYDVQQFEwsx"
                    + "NDAwNjUyOTc1OTEqMCgGA1UEAwwhTk9WSU4gQ0hPQiBWQSBTQU5BVCBBUklZQSBb"
                    + "U3RhbXBdMRowGAYJKoZIhvcNAQkBFgthQHlhaG9vLmNvbTCCASIwDQYJKoZIhvcN"
                    + "AQEBBQADggEPADCCAQoCggEBANX4E90uq1PahQT/ajpCFhUYEEv0lDRxLWCNb+Z7"
                    + "3LWHLPPIxU8a/Q1pk17ysjk1+H2dGeG1RnbDXWHW0Y8kfSS3xHV3gwc2BxrirGRT"
                    + "BQsjHMfUX2E8RjYdUlR3HYKpdGrIZBhEP5yTK3FJlEyBV1SjM+gHQm1f9swTrulU"
                    + "l5bFP7QTr4TsCohyMUa1aaZRXbPqg2PxEGF7h5+gD07lEsM1qgCrtGcg50MRdfiy"
                    + "xPZ9qzILvhBGxUCL0TqNWlhN8PWOXCDlEDeHbEWYoEKGolrpw50ARdWD9Spe/Yr0"
                    + "K5kuXXHypD+g2lEqgroBp6AtQ3KbxgkAQ6FllIzJjax+BzcCAwEAAaOB2TCB1jAf"
                    + "BgNVHSMEGDAWgBS/+A0zKqOnpUjzbEI29OakD8q0UzA0BggrBgEFBQcBAQQoMCYw"
                    + "JAYIKwYBBQUHMAGGGGh0dHA6Ly92YS5wa2kuY28uaXIvb2NzcDATBgNVHSUEDDAK"
                    + "BggrBgEFBQcDAjA5BgNVHR8EMjAwMC6gLKAqhihodHRwczovL3ZhLnBraS5jby5p"
                    + "ci9QS0lTaWx2ZXJDQTAwMDEuY3JsMB0GA1UdDgQWBBQCPH1lH8evVFsstYXony4g"
                    + "iBdEVDAOBgNVHQ8BAf8EBAMCBsAwDQYJKoZIhvcNAQELBQADggEBAK8u94eUYU7S"
                    + "O1f47mWzIjCA3aounX4WuIuj/N852pwiVXw3T2ygxk2pZbIo+MiDABjwUwrH+82M"
                    + "amGsHnrF77+N0c7uKEzm3JTCSfyzaE7DZPFbCh72QRquny3JkKhhR8kj3Y7VORqh"
                    + "90vRzw+jOn05PijB9BoJRA6vID+dDWuVqYJ6kT7UCH3Kpi0ARFnwh4VDy9T4drMF"
                    + "woV6Ec/bf2fYF+S2l2J5tiITgrPhkYwX79PwcLwYm2XelPcqbfjHy5Ux0sIRPtOu"
                    + "UWglFvnFP74LdEoNS6But99mQxOpRamM77AeBPdnFPOF4qgEyrYdvrJXUU7Rsvz9"
                    + "4hTbWQjnHbk=";

    @Test
    void extractSerialNumber_decodesSubjectSerialFromBase64StampCertificate() {
        String serial = CertificateSubjectUtil.extractSerialNumber(STAMP_CERTIFICATE);

        assertThat(serial)
                .isEqualTo("14006529759")
                .doesNotStartWith("[B@");
    }
}
