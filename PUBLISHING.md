# Publishing the Spring Boot SDK to Maven Central

Steps 1 and 2 are only needed once per machine. For each release, set the new version in `pom.xml` and `MailvoidrDefaults.VERSION` first.

## 1. Prerequisites

- Sonatype Central account: https://central.sonatype.com
- Domain verification for `com.mailvoidr` (DNS TXT on `mailvoidr.com` or GitHub org verification)
- GPG key for signing artifacts

Generate a GPG key if needed:

```bash
gpg --full-generate-key
gpg --list-secret-keys --keyid-format long
gpg --keyserver keyserver.ubuntu.com --send-keys YOUR_KEY_ID
```

## 2. Configure Maven credentials locally

Create or update `~/.m2/settings.xml`:

```xml
<settings>
  <servers>
    <server>
      <id>central</id>
      <username><!-- Central portal token username --></username>
      <password><!-- Central portal token password --></password>
    </server>
  </servers>
  <profiles>
    <profile>
      <id>ossrh</id>
      <properties>
        <gpg.keyname>YOUR_KEY_ID</gpg.keyname>
        <gpg.passphrase>YOUR_PASSPHRASE</gpg.passphrase>
      </properties>
    </profile>
  </profiles>
  <activeProfiles>
    <activeProfile>ossrh</activeProfile>
  </activeProfiles>
</settings>
```

Generate the Central portal token under **Account → Generate User Token**.

## 3. Dry-run locally

```bash
./mvnw clean verify
```

This compiles, runs tests, and attaches `-sources.jar` and `-javadoc.jar`.

## 4. Publish release `0.2.0`

```bash
./mvnw clean deploy -Prelease
```

The `release` profile enables GPG signing and the Sonatype Central Publishing plugin.

## 5. Verify on Maven Central

After sync (usually minutes to a few hours):

```bash
curl -s "https://search.maven.org/solrsearch/select?q=g:com.mailvoidr+AND+a:mailvoidr-spring-boot-starter&rows=1&wt=json"
```

Users can then install with:

```xml
<dependency>
    <groupId>com.mailvoidr</groupId>
    <artifactId>mailvoidr-spring-boot-starter</artifactId>
    <version>0.2.0</version>
</dependency>
```

## 6. Optional: GitHub Actions release workflow

Store these secrets in GitHub:

- `OSSRH_USERNAME`
- `OSSRH_PASSWORD`
- `GPG_PRIVATE_KEY` (ASCII-armored export)
- `GPG_PASSPHRASE`

Example deploy command for CI:

```bash
mvn -B clean deploy -Prelease \
  -Dgpg.passphrase="$GPG_PASSPHRASE"
```

Import the private key in CI before deploy:

```bash
echo "$GPG_PRIVATE_KEY" | gpg --batch --import
```

## 7. Interim option before Maven Central approval

If a customer cannot wait, publish via JitPack from your GitHub repo:

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>

<dependency>
    <groupId>com.github.YOUR_ORG.mailvoidr</groupId>
    <artifactId>mailvoidr-spring-boot-starter</artifactId>
    <version>MAIN-SNAPSHOT</version>
</dependency>
```

Replace coordinates with your actual GitHub org/repo path.

## Version bumps

1. Update `<version>` in `pom.xml`
2. Run `./mvnw clean verify`
3. Tag `sdks/springboot/v0.x.y`
4. Run `./mvnw clean deploy -Prelease`
