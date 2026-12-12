# Permanent signing key (do this once)

Without a fixed key every build is signed differently, so Android refuses to update
the app over an older install. With a key stored as GitHub secrets, every release is
signed the same way and updates install over each other.

IMPORTANT: back up `cubeloader.jks` and write down its passwords. If you lose them
you can never publish an update that installs over old versions.

## 1. Make the key (in Termux)

```
pkg install openjdk-17 gh
keytool -genkeypair -v -keystore ~/cubeloader.jks -alias cubeloader \
  -keyalg RSA -keysize 2048 -validity 10000
```

Pick a password when asked (use the same one for the key password).
Answer the name questions however you like.

## 2. Log in to GitHub CLI with your token

```
echo YOUR_TOKEN | gh auth login --with-token
```

## 3. Save the key as GitHub secrets

```
base64 -w0 ~/cubeloader.jks | gh secret set KEYSTORE_BASE64 --repo aarush-soni/CubeLoader
gh secret set KEYSTORE_PASSWORD --repo aarush-soni/CubeLoader
gh secret set KEY_ALIAS --repo aarush-soni/CubeLoader --body cubeloader
gh secret set KEY_PASSWORD --repo aarush-soni/CubeLoader
```

The commands without `--body` ask you to type the value.

## 4. Release as usual

```
./release.sh 0.2.0 "What changed"
```

The first signed release needs one uninstall of the old app. After that, updates install over it.
