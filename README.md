# Eppo Android SDK

[![Test](https://github.com/Eppo-exp/android-sdk/actions/workflows/test.yaml/badge.svg)](https://github.com/Eppo-exp/android-sdk/actions/workflows/test.yaml)  
[![Maven Central](https://maven-badges.herokuapp.com/maven-central/cloud.eppo/android-sdk/badge.svg)](https://maven-badges.herokuapp.com/maven-central/cloud.eppo/android-sdk)

[Eppo](https://geteppo.com) is a feature management and experimentation platform. This SDK enables
feature flagging, experimentation, and contextual multi-armed bandits for Eppo customers. An API key is required to use it.

## Features

- **Feature Flags**: Toggle features on/off for users
- **Experiments**: Run A/B tests with statistical rigor
- **Contextual Bandits**: Optimize decisions using contextual multi-armed bandits

## Usage

### build.gradle:

```groovy
dependencies {
  implementation 'cloud.eppo:android-sdk:4.11.1'
}

dependencyResolutionManagement {
  repositories {
    mavenCentral()
    maven {
      url "https://central.sonatype.com/repository/maven-snapshots/"
    }
  }
}
```
Snapshots of the development version are available in [Maven Central's snapshots repository](https://central.sonatype.com/repository/maven-snapshots).

## Releasing a new version

You can simply [draft a new release on GitHub](https://github.com/Eppo-exp/android-sdk/releases) and then CI will take care of the rest.

For publishing a release locally, instead, follow the steps below.

### Prerequisites

1. [Generate a user token](https://central.sonatype.org/publish/generate-token/) on `central.sonatype.com`;
2. [Configure a GPG key](https://central.sonatype.org/publish/requirements/gpg/) for signing the artifact. Don't forget to upload it to the key server;
3. Make sure you have the following vars in your `~/.gradle/gradle.properties` file:
    1. `mavenCentralUsername` - User token username for Central Portal generated in step 1
    2. `mavenCentralPassword` - User token password for Central Portal generated in step 1
    3. `signing.keyId` - GPG key ID generated in step 2
    4. `signing.password` - GPG key password generated in step 2
    5. `signing.secretKeyRingFile` - Path to GPG key file generated in step 2

Once you have the prerequisites, follow the steps below to release a new version:

1. Bump the project version in `build.gradle`
2. Run `./gradlew eppo:publish -Prelease` or `./gradlew eppo:publish -Psnapshot`
3. For releases, run `./gradlew eppo:publishAndReleaseToMavenCentral -Prelease` to automatically release to Maven Central

## Quick Start

### Basic Initialization

```java
EppoClient eppoClient = new EppoClient.Builder("your-api-key", application)
    .assignmentLogger(event -> {
        // Log assignment events to your analytics system
    })
    .buildAndInit();
```

### Using Contextual Bandits

To use contextual multi-armed bandits, you need to provide a `BanditLogger`:

```java
EppoClient eppoClient = new EppoClient.Builder("your-api-key", application)
    .assignmentLogger(event -> {
        // Log assignment events
    })
    .banditLogger(banditEvent -> {
        // Log bandit events to your analytics system
        // This data is used to train the bandit model
        Log.d("Eppo", "Bandit: " + banditEvent.getBandit() + 
              " Action: " + banditEvent.getAction() +
              " Probability: " + banditEvent.getActionProbability());
    })
    .buildAndInit();
```

### Getting Bandit Actions

```java
// Define subject attributes (user context)
ContextAttributes subjectAttributes = new ContextAttributes(
    new Attributes().put("age", EppoValue.valueOf(25)),        // numeric
    new Attributes().put("country", EppoValue.valueOf("US"))   // categorical
);

// Define available actions with their attributes
BanditActions actions = new BanditActions();
actions.put("promo-a", new ContextAttributes(
    new Attributes().put("discount", EppoValue.valueOf(10)),
    new Attributes().put("category", EppoValue.valueOf("electronics"))
));
actions.put("promo-b", new ContextAttributes(
    new Attributes().put("discount", EppoValue.valueOf(20)),
    new Attributes().put("category", EppoValue.valueOf("clothing"))
));

// Get the bandit action
BanditResult result = eppoClient.getBanditAction(
    "promotion-bandit-flag",    // flag key
    "user-123",                  // subject key
    subjectAttributes,           // subject context
    actions,                     // available actions
    "default-promo"              // default value
);

// Use the result
String variation = result.getVariation();  // The assigned variation
String action = result.getAction();        // The recommended action (or null if not a bandit)
```

## Getting Started
For information on usage, refer to our [SDK Documentation](https://docs.geteppo.com/sdks/client-sdks/android/).
