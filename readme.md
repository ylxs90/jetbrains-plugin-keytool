# SSL Certificate Viewer (IntelliJ Platform Plugin)

View SSL/TLS certificate details directly inside IntelliJ-based IDEs. The plugin adds a certificate-aware file type and an editor preview that shows parsed certificate data alongside the raw file (for text-based formats).

**Features**
1. Certificate preview for common formats.
1. Text + preview layout for PEM/CRT/CER/CSR files.
1. Binary preview for DER and PKCS#12 (`.p12`/`.pfx`) files.
1. Password prompt for encrypted PKCS#12 files.
1. Key fields shown at a glance: subject, issuer, validity, algorithms, SANs, and SHA-256 fingerprint.
1. Raw details tab for deeper inspection.

**Supported Formats**
1. PEM (`.pem`, `.crt`, `.cer`)
1. DER (`.der`)
1. PKCS#12 (`.p12`, `.pfx`)
1. CSR (`.csr`)

**Usage**
1. Open a supported certificate or CSR file in your IDE.
1. The editor will show a preview tab (or split view for text formats).
1. For encrypted PKCS#12 files, enter the password when prompted.

**Build**
```bash
./gradlew buildPlugin
```

The packaged plugin will be generated in `build/distributions`.

**Tech Notes**
1. Parsing is implemented with Bouncy Castle.
1. The preview is provided through a custom `FileEditorProvider`.

