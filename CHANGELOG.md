# Changelog

This is the changelog file of the sw360 project. It starts with the first
release being provided at eclipse/sw360. For older releases, please refer to
the first project location:

https://github.com/eclipse-sw360/sw360/releases

## sw360-20.2.0
This is the next minor release 20.2.0 of SW360. It includes numerous features, 
corrections, and improvements over the previous release 
[20.2.0-rc-1](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.2.0-rc-1)

Highlight of the changes includes:

* **Nouveau Search & Filtering:** Migrated search across the application to a
  shared Nouveau infrastructure, making it consistent and developer friendly,
  improved sorting, pagination, and literal tag matching.
* **REST API & Integrations:** Added project attachment-usage replacement,
  ADS information, and release FOSSology status. Updated Java client adapters
  and models, made maximum page size configurable, and improved HTTP error
  mapping.
* **Exports, License Disclosures & SBOM:** Added CSV, JSON, and XML component
  reports and Excel obligation exports, unified spreadsheet export paths. Fixed
  CycloneDX exports, SPDX imports, and package-url handling.
* **Security & Access Control:** Applied visibility checks within Lucene
  queries, improved security-user access, hardened attachment filesystem paths,
  and added S/MIME signing for outgoing emails.
* **Workflow Reliability & Performance:** Improved closed-project edit
  controls, FOSSology completion handling, and periodic full vulnerability
  syncs. Optimized project tabs count,  ECC and license clearing endpoints.
* **Upgrade Compatibility:** `5f1bac360` (`feat(projects): add strict closed
  project check`) explicitly identifies a breaking HTTP behavior change:
  rejected closed-project updates return `403` instead of `500`. Review
  client error handling and the `projects.closed.update.strict` setting
  before upgrading.
* **Database Requirement:** CouchDB 3.5.3 or later must be installed before
  upgrading to this release to support the Nouveau search infrastructure.
* **Unlink subprojects from parent project:** Adds PATCH `/projects/{id}/unlink/projects` to 
  unlink one or more sub projects from a parent project. Only the relationship is removed; 
  the projects and their data are not touched.
* **Version sorting for releases:** Adds version sorting for releases in the release search API. 
  The sorting is based on semantic versioning and can be used to sort releases in ascending or 
  descending order.
* **Honor group-scoped clearing admin:** Allow a `CLEARING_ADMIN` whose primary or secondary 
  department matches a project's Business Unit to modify that project directly, without 
  project-level membership or a Moderation Request.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Amrit Kumar Verma <amrit.verma@siemens.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> rudra-superrr <prabhuchopra@gmail.com>
> saad-mohammed1 <mohammed.saad@siemens-healthineers.com>
> Shivani Reddy <shivanireddy783@gmail.com>
> Vishakha7-Kumari <singhdaisy669@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `654b9f9d2` feat(Project): Add rest api to unlink subprojects from parent project directly
* `f47892c85` feat(Component): implement version sorting for release
* `db6e836d1` feat(Packages): Add Bower package manager support

### Corrections
* `01560006b` fix(report): licenseInfo report
* `f27283788` Revert "fix(report): Report download for projects with large release and license"
* `8db02f661` fix(ci): exempt Dependabot from PR quality gate
* `acdf6fc1e` fix(report): Report download for projects with large release and license
* `faf35b28b` fix(projects): honor group-scoped clearing admin
* `0585a476c` fix(obligation): reopen affected obl new releases
* `b99e8afe4` fix(sbom): harden sbom export failure error handling
* `6d03545ed` fix(sbom): fix the failing ci tests
* `a72fa816e` fix(sbom): return meaningful error message when sbom export fails

### Infrastructure
* `6f6f9191d` chore(release): changelog for release v20.2.0-rc-2
* `ced90a792` chore(deps): bump spring-boot.version from 4.1.1 to 4.1.2
* `449790009` chore(deps): bump keycloak.version from 26.7.4 to 26.8.1
* `e5eba5fe4` chore(deps): bump github/codeql-action/init from 4.39.1 to 4.39.2
* `185f9eb03` chore(deps): bump github/codeql-action/upload-sarif
* `a512ad92e` chore(deps): bump actions/github-script from 7.0.1 to 9.0.0
* `a40ea3b0b` chore(deps): bump mockito.version from 5.23.0 to 5.24.0
* `a84b55e2d` chore(deps): bump github/codeql-action/analyze from 4.39.1 to 4.39.2
* `d4aebbfb8` chore(deps): bump step-security/harden-runner from 2.21.1 to 2.22.3
* `00de8461c` chore(deps): bump keycloak/keycloak from 26.8.1 to 26.8.2
* `cbe76b2d0` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `7bb4a4e4f` chore(ci): add PR quality gate and improve PR template

## sw360-20.2.0-rc-1
This is the first release candidate for SW360 in the line of the next minor
release version 20.2.0 of SW360. The candidate includes numerous features,
corrections, and improvements over the previous release
[20.1.0](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.1.0)

This release serves as a preview of the upcoming version 20.2.0 for testing and
should not be used in production environments.

Highlight of the changes includes:
* **Nouveau Search & Filtering:** Migrated search across the application to a
  shared Nouveau infrastructure, making it consistent and developer friendly,
  improved sorting, pagination, and literal tag matching.
* **REST API & Integrations:** Added project attachment-usage replacement,
  ADS information, and release FOSSology status. Updated Java client adapters
  and models, made maximum page size configurable, and improved HTTP error
  mapping.
* **Exports, License Disclosures & SBOM:** Added CSV, JSON, and XML component
  reports and Excel obligation exports, unified spreadsheet export paths. Fixed
  CycloneDX exports, SPDX imports, and package-url handling.
* **Security & Access Control:** Applied visibility checks within Lucene
  queries, improved security-user access, hardened attachment filesystem paths,
  and added S/MIME signing for outgoing emails.
* **Workflow Reliability & Performance:** Improved closed-project edit
  controls, FOSSology completion handling, and periodic full vulnerability
  syncs. Optimized project tabs count,  ECC and license clearing endpoints.
* **Upgrade Compatibility:** `5f1bac360` (`feat(projects): add strict closed
  project check`) explicitly identifies a breaking HTTP behavior change:
  rejected closed-project updates return `403` instead of `500`. Review
  client error handling and the `projects.closed.update.strict` setting
  before upgrading.
* **Database Requirement:** CouchDB 3.5.3 or later must be installed before
  upgrading to this release to support the Nouveau search infrastructure.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Agastya Kataria <katariaa@tcd.ie>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Amrit Kumar Verma <amrit.verma@siemens.com>
> Ashutosh Panda <ashutoshpanda.india@gmail.com>
> bavithbabu <bavithbabu25@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> Honey Verma <honeyverma8240@gmail.com>
> kavya685 <kavyapopat95@gmail.com>
> melbiialy <mahmoudelbialy109@gmail.com>
> Nikesh Kumar <kumar.nikesh@siemens.com>
> Nitish <nitishsahani0708@gmail.com>
> Pratyay-Patel <pratyay.a.patel@gmail.com>
> rudra-superrr <prabhuchopra@gmail.com>
> Rupesh Kumar Sah <rupeshshah.b86@gmail.com>
> saad-mohammed1 <mohammed.saad@siemens-healthineers.com>
> Sai Swethan <saiswethandhussa@gmail.com>
> Sandip Mandal <sandipsmmandal02@gmail.com>
> shashikant-38 <patilshashikant4508@gmail.com>
> Shivani Reddy <shivanireddy783@gmail.com>
> Vishakha7-Kumari <singhdaisy669@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `d6780da99` feat(client): updated client adapters and related models as per latest back end API
* `bcfe020df` feat(Project): Excel export for obligation
* `273ef8f5e` feat(docker): Add missing properties
* `a983e101d` feat(attachmentusages): create an endpoint to replace attachment usages of a project
* `5e344c611` feat(obligation): warn when multiple CLI files are accepted for a release
* `63cfce577` feat(cvesearch): add findCpes with docs
* `633fd6e90` feat(cvesearch): add findCpes to search CPEs by vendor, product and version
* `28762bbc9` feat(rest): add conditional API response caching for getAllComponents
* `4243221b2` feat(rest): add ADS information endpoint
* `81c790e30` feat(export): add CSV, JSON, and XML export for component reports
* `e2de9c31c` feat(docker): Add schedule configs
* `c851ddae5` feat(config): add configuration to edit  user general information
* `1a956eef7` feat(ReadmeOSS): Fix issues on license info generation
* `f334102df` feat(report): allow filtering Projects with Rel
* `8bb6550f1` feat(resourceserver): add FOSSology status endpoint for release
* `5f1bac360` feat(projects): add strict closed project check
* `0f7bd5ac6` feat(projects): sort groups before returning
* `8ec6c7781` feat(api): exit early if auth fails
* `f14bac2a5` feat(releases): add permission check to lucene
* `16c07f8bf` feat(components): add permission check to lucene
* `d069eb9ad` feat(projects): add permission check to lucene
* `4a7f7b251` feat(api): make max page size configurable
* `45d2f315c` feat(sbom): Fix license and add sbom pipeline
* `83aed7c14` feat(clearingRequest): Add new params and date filters for advanced filter
* `7b6679389` feat(release): search releases in a component for merging
* `7f7ed3d02` feat(search): enhance search test cases
* `a113c27d1` feat(Package): Migrate package search to nouveau infrastructure
* `824790fd9` feat(obligations): fix pagination for obligations
* `8623ac8dc` feat(license): nouveau search migration for licenses endpoint
* `87468c92a` feat(obligations): revert to complex queries
* `684b3ee14` feat(search): structure for complex queries
* `53030c913` feat(vendor): Migrate vendor search to nouveau infrastructure
* `92c390a25` feat(vuln): add doc for sorting
* `f8c29ea1a` feat(user): add doc for sorting
* `d34bb0512` feat(release): add new searc field searchText
* `238552781` feat(components): add new field searchText for filters
* `428b9aa08` feat(User): user search nouveau migration
* `4607bce70` feat(projects): create new quick filter field
* `39c17669d` feat(release): migrate release search to nouveau infrastructure
* `36db11007` feat(component): migrate component search to nouveau
* `a067cd95c` feat(build): run builds on search branch
* `e3eec0c3f` feat(base): add new index types string and default
* `2c670b139` feat(projects): migrate to new BaseNouveauSearch
* `cd3a5a6ca` feat(nouveau): update BaseNouveauSearchHandler
* `4d6b087ca` feat(search): migrate generic search to new infra
* `53a44974e` feat(projects): migrate to new search infra
* `7a46d59e7` feat(search): prepare base for new search infra
* `94fb004de` feat(email): S/MIME sign outgoing emails
* `f69059178` feat(ci): put coverage report in summary

### Corrections
* `1a38e0f6a` fix(script): create CouchDB test admin from env vars
* `f1ab24ebc` fix(license): initialize obligation search handlers in injectable constructor
* `39f2fdc9a` fix(backend): export linked releases in CycloneDxBOMExporter even when no package release overlaps
* `6cff09b1a` fix(connector): type check doc before deserialize
* `b74ac8325` fix(rest): return full project ECC releases and add searchText lucene filter
* `fdf8daa4c` fix(ModerationRequest): Improve handling of component additions and deletions in moderation requests
* `c6a30e26f` fix(ModerationRequest): Combine pending release moderation request diffs to prevent overwriting
* `bd062d5c9` fix(backend): preserve references for same-name licenses
* `b8d1a7d7a` fix(attachment): edit attachment will show missing fields
* `bc3b629d3` fix(Project): Implement literal tag search with non-tokenized matching and implicit wildcard
* `22eda36d5` fix(User): resolve user lookup for Keycloak-normalized email casing
* `af4a29025` fix(backend): restore periodic full SVM syncs
* `e6679cba4` fix(search): use the fixed score sorting string
* `814edda93` fix(svm): set child app id for child projects
* `4054005fe` fix(clearingRequest): include scan-available releases in total release count
* `09fa5989e` fix(backend): use isPresent()/getValue() instead of Optional.toString() parsing in SpdxBOMImporter
* `f747c71c4` fix(rest): map SW360Exception error code to correct HTTP status
* `ac8b8f9d1` fix(backend): preserve bulk deletion rollback snapshots
* `19fc2037f` fix(release): use authoritative CouchDB count for unrestricted lucene total
* `d503979d9` fix(Project): Set mock license fullname to license id
* `e8c974e93` fix(project): fixed backend handled fields on duplicate project
* `8f39a7385` fix(project): fixed fields set by backend on duplicate project
* `a3c75de18` fix(search): trim trailing whitespace from composite search names
* `5b0d6ef8a` fix(Project): Refactor license fallback handling to use consistent mock license and avoid license creation
* `3ffa4b32f` fix(projects): fix stric update of closed project
* `7f504ff1f` fix(component): Fixed component visibility
* `ea47d8506` fix(datahandler): deduplicate multi-value package-url external ids
* `416fb86e9` fix(fossology): treat manual FOSSology report completion as success when report download is disabled
* `ead92cc94` fix(clients): remove unused FutureUtils.sequence()
* `5457c8d20` fix(nouveau): prevent shared authenticator mutation
* `d91328f9f` fix(backend): add self-merge guard to mergeVendors, mergeComponents, mergeReleases
* `5e9579427` fix(licenseinfo): use case-insensitive license type comparison
* `f463ad2b0` fix: prevent moderation requests for automated FOSSology externalToolProcess updates
* `11f7ac357` fix(Release): Add comment field for moderation requests when updating releases
* `d7e086fdf` fix(ModerationRequest): Reject duplicate attachment requests with a clear comment
* `71c14cc8e` fix(rest): Exempt security user on allowed apis
* `48c44dd0c` fix(projects): fix sorting by state in projects in lucene search
* `457661718` fix(sw360): removing unsupported version
* `ddba815e0` fix(ci): report true on Build and Test for docker
* `e2431450e` fix(releases): allow security user to fetch batch
* `e5ad6d395` fix(cd): add the missing props for docker env
* `6aee55916` fix(sbom): return 400 when project has no linked releases or packages on sbom export (#4101)
* `459a80921` fix(project): minor fixes for linkProjects API
* `6b14d02ff` fix(rest): Reset duplicated project state and phase-out date defaults
* `5aa0fa231` fix(fossology): disable fossology report download functionality
* `ea0e6f3e8` fix(project): fix CLOSED_PROJECT_EDITABLE_FIELDS
* `7ab98e92e` fix(rest): Reset obligation status to OPEN when duplicating projects.
* `d3a1f1dd3` fix(projects): add missing Lead Architect to resp
* `e69f1b198` fix(release): add main and other licenses
* `36e48b4c6` fix: fix invalid XHTML in license info output
* `d53a24d6c` fix(licenseinfo): populate acknowledgements in XHTML/TXT license disclosure
* `3bd8fb408` fix(licenseinfo): style docx hyperlinks blue underline, no dup text
* `a031c1b99` fix(sort): fix sorting by timestamp in moderation requests
* `e2ec8a911` fix(rest): avoid duplicate release names in DOCX disclosure
* `a26cc8857` fix(fossology): fix fossology integration
* `80c7d8ee4` fix(backend): harden attachment filesystem path handling
* `0c8c96db1` fix(rest): return 404 when patching a non-existent vendor
* `b3827e17e` fix(rest): make UI API token config keys fully DB-config-driven
* `e170cd42c` fix(Release): invalid source code url
* `7706e13cf` fix(ip): add missing thrid party licenses
* `496823c31` fix(Project): Add readmeOssObligationCount in obligation api
* `2cc55d708` fix(#4066): return meaningful pURL error message to API caller.
* `da618070f` fix(ci): add a consolidated Build and Test job
* `6ab5583c5` fix(rest): route empty lucene calls for components
* `78798e8d0` fix(rest): send email notifications to both creators and reviewers for clearing request and moderation request changes
* `111fa0803` fix(Project): Update multiple obligations
* `a8a09976a` fix(search): fix moderation request search
* `9b1993d64` fix(release): single-character version searches
* `839af0278` fix(query): remove extra braces added by query builder
* `c17771eea` fix(reports): migrate License and Vendor exports
* `c0e8ee63f` fix(components): unify spreadsheet export
* `7e431011d` fix(projects): unify email and direct excel export
* `b1a44cb72` fix(package): fix merge conflicts
* `cd8cfb61c` fix(sort): Sort by name by default where ever applicable
* `7490aca1c` fix(packages): fix search and refactor filter
* `aab75e3d5` fix(search): support building queries from a set of strings
* `1a8a104dc` fix(projects): add id to filter param
* `86608777c` fix(User): fullname user search
* `bfa4a2746` fix(query): remove redundant plus sign from query
* `9f62b0944` fix(search): fix handling of date fields
* `42eb40e05` fix(component): add missing analyzer overrides
* `c492c21b8` fix(rest): improve the code of filter getFilteredReleases by component type and clearing state
* `cccd8e28a` fix(Project): Display correct license obligation count
* `f07d9898c` fix(project): fix releases list in obligation page.
* `d49e7a084` fix(projects): handle private sub-projects
* `8052a660b` fix(rest): show ECC pill in red when open ECC exists.
* `9d52a2fec` fix(package): Added indexing and pagination for retrieval

### Infrastructure
* `94a178877` docs(attachmentusage): add docs for put attachmentusages endpoint
* `1cfa4870e` refactor: enforce constructor injection architecture rules
* `76b01644f` chore(deps): update all Docker base images
* `12599538c` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `ac2f27015` chore(deps-dev): bump org.codehaus.mojo:versions-maven-plugin
* `ac2fef030` chore(deps): bump jackson.version from 2.22.3 to 2.22.4
* `0dc15378b` chore(deps): upgrade cyclonedx-core-java from 13.3.0 to 13.4.0
* `550a4885d` chore(deps): upgrade cyclonedx-core-java from 12.2.0 to 13.3.0
* `78749f78b` chore(deps): bump keycloak/keycloak from `79c623a` to `a78d6b7`
* `a8909970c` chore(deps): bump org.jacoco:jacoco-maven-plugin from 0.8.15 to 0.8.16
* `996e510c6` chore(deps): bump commons-codec:commons-codec from 1.22.1 to 1.23.0
* `5588dc056` chore(deps): bump spring-security.version from 7.1.1 to 7.1.2
* `5fe2f8cbc` chore(deps): bump github/codeql-action/analyze from 4.39.0 to 4.39.1
* `551f9b634` chore(deps): bump github/codeql-action/init from 4.39.0 to 4.39.1
* `c56a72f2f` chore(deps): bump github/codeql-action/upload-sarif
* `f0a276550` chore(deps): bump step-security/harden-runner from 2.22.2 to 2.22.3
* `265cd0519` chore(deps): bump docker/login-action from 4.6.0 to 4.7.0
* `bc207313f` chore(deps): bump https://github.com/pylint-dev/pylint
* `2efd6dfb8` refactor: change gson implementation to use jackson instead
* `88edf238b` test(rest): add unit tests for Sw360LicenseInfoService
* `50c1d2eb7` chore(deps): bump github/codeql-action/upload-sarif
* `1d17af99f` chore(deps): bump actions/setup-java from 6.0.1 to 6.1.0
* `abf2edbc2` chore(deps): bump github/codeql-action/init from 4.38.3 to 4.39.0
* `8e6ec3ba2` chore(deps): bump step-security/harden-runner from 2.22.1 to 2.22.2
* `ac190bdbf` chore(deps): bump github/codeql-action/analyze from 4.38.3 to 4.39.0
* `48de41c5f` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `58c63af14` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `4a816eb13` chore(deps): bump jgiven.version from 2.0.3 to 3.0.0
* `37901d637` chore(deps): bump org.ow2.asm.version from 9.11 to 9.11.1
* `1be810058` chore(deps): bump ossf/scorecard-action from 2.4.4 to 2.5.0
* `a5d59432b` chore(deps): bump step-security/harden-runner from 2.22.0 to 2.22.1
* `59eecbb3f` chore(deps): bump github/codeql-action/init from 4.38.2 to 4.38.3
* `78bffecbe` chore(deps): bump github/codeql-action/analyze from 4.38.2 to 4.38.3
* `94f4c8bca` chore(deps): bump actions/upload-artifact from 7.0.1 to 7.0.2
* `a6fb69170` chore(deps): bump keycloak/keycloak from 26.8.0 to 26.8.1
* `7e3128952` chore(deps): bump org.apache.maven.plugins:maven-compiler-plugin
* `40d774a15` chore(deps): bump org.ow2.asm.version from 9.10.1 to 9.11
* `f4330de5b` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `9adf9576c` chore(deps): bump com.google.guava:guava from 33.7.0-jre to 33.7.2-jre
* `d7af15b99` chore(br-proj-001): allow clearing admin to update
* `15e62ff1e` chore(license): If no fullName use shortName as fullName
* `965e7ffa5` refactor: replace field injection with constructor injection
* `0b5eadade` perf(projects): batch-resolve releases for tabCounts and vulnerabilities to avoid N+1 queries
* `dc4051f86` test(rest): add unit test for LicenseInfoController and update ArchUnit rules
* `e6141ba3c` refactor(test): align AttachmentCleanUpSpecTest naming and eliminate ArchUnit ratio exclusion
* `6e130ed33` refactor(ReleaseController): shifts all the non-api methods to service classes
* `1195ce95e` chore(deps): bump step-security/harden-runner from 2.21.1 to 2.22.0
* `034cb7738` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.18.12 to 1.18.14
* `de22a28ff` chore(deps): bump org.projectlombok:lombok from 1.18.46 to 1.18.48
* `8a21dc517` chore(deps-dev): bump io.github.git-commit-id:git-commit-id-maven-plugin
* `05299d1b0` chore(deps-dev): bump org.cyclonedx:cyclonedx-maven-plugin
* `f6dd1410d` chore(deps): bump com.fasterxml.jackson.core:jackson-databind
* `29fe87a03` chore(deps): bump github/codeql-action/init from 4.38.1 to 4.38.2
* `6d9d0d3be` chore(deps): bump github/codeql-action/analyze from 4.38.1 to 4.38.2
* `a9fddf24b` chore(deps): bump github/codeql-action/upload-sarif
* `02789060b` chore(deps): bump joda-time:joda-time from 2.14.3 to 2.14.4
* `66bacd2ff` chore(deps): bump slf4j.version from 2.0.19 to 2.0.20
* `026f0d35d` chore(deps): bump com.tngtech.archunit:archunit-junit5
* `59ff54269` chore(deps): bump org.owasp.encoder:encoder from 1.4.0 to 1.5.0
* `e9d4dc40d` chore(deps): bump keycloak/keycloak from 26.7.4 to 26.8.0
* `1f274e2b4` chore(deps): bump https://github.com/pylint-dev/pylint
* `c45639fb2` chore(deps): bump github/codeql-action/upload-sarif
* `a9d7131e7` chore(deps): bump github/codeql-action/analyze from 4.38.0 to 4.38.1
* `808d6b90b` chore(deps): bump github/codeql-action/init from 4.37.9 to 4.38.1
* `8e61f9eee` chore(deps): bump org.codehaus.plexus:plexus-utils from 4.0.3 to 4.1.0
* `7e74c3daa` chore(deps): bump keycloak.version from 26.7.3 to 26.7.4
* `557ed1947` chore(deps): bump slf4j.version from 2.0.18 to 2.0.19
* `680fccdb7` chore(deps): bump bouncycastle.version from 1.85 to 1.86
* `6a7c1dbe9` refactor(fossology): refactor logic which returns fossology processing info of release
* `0e52db493` test(rest): cover FossologyAdminController configData endpoint
* `d40b0de58` chore(deps): bump com.squareup.okhttp3:okhttp-bom from 5.4.0 to 5.5.0
* `2e16caf2f` chore(deps): bump keycloak/keycloak from 26.7.3 to 26.7.4
* `08cadeb26` chore(deps): bump org.codehaus.mojo:build-helper-maven-plugin
* `f7626076f` chore(deps): bump org.bitbucket.b_c:jose4j from 0.9.6 to 0.9.7
* `2d33cc0b7` chore(deps): bump docker/setup-buildx-action from 4.3.0 to 4.4.0
* `c85c17b89` chore(deps): bump keycloak.version from 26.7.2 to 26.7.3
* `1f9453245` chore(deps): bump docker/build-push-action from 7.3.0 to 7.4.0
* `0b60e364b` chore(deps): bump github/codeql-action/analyze from 4.37.9 to 4.38.0
* `e823f925b` chore(deps): bump docker/setup-qemu-action from 4.3.0 to 4.4.0
* `47afcac2c` chore(deps): bump actions/setup-java from 6.0.0 to 6.0.1
* `2b4ae36b0` docs: improve README onboarding instructions
* `b9a780234` chore(deps): bump springframework.version from 7.0.8 to 7.0.9
* `f03fe73be` chore(deps): bump com.ibm.cloud:cloudant from 0.10.20 to 0.10.21
* `26f61a202` chore(deps): bump spring-boot.version from 4.1.0 to 4.1.1
* `2346d801c` chore(deps): bump keycloak.version from 26.7.1 to 26.7.2
* `fb19812cc` docs(rest): update OAuth2 token request documentation
* `03a18fea7` chore(deps): bump keycloak/keycloak from 26.7.1 to 26.7.3
* `dac383f4a` chore(deps): bump spring-security.version from 7.1.0 to 7.1.1
* `673b47383` chore(deps): bump github/codeql-action/analyze from 4.37.8 to 4.37.9
* `b7fc31144` chore(deps): bump step-security/harden-runner from 2.21.0 to 2.21.1
* `763fc6db2` chore(deps): bump docker/setup-qemu-action from 4.2.0 to 4.3.0
* `0e4f0bc41` chore(deps): bump github/codeql-action/upload-sarif
* `cc710be53` chore(deps): bump github/codeql-action/init from 4.37.8 to 4.37.9
* `446d66e39` perf(projects): optimize license clearing endpoint
* `5f5f4f348` chore(utils): make thrift check recursive
* `b3af5feef` chore(deps): bump https://github.com/pylint-dev/pylint
* `ce7ee2151` perf(projects): optimizations for ecc and clearing
* `12ee5e798` chore(deps): bump actions/setup-java from 5.7.0 to 6.0.0
* `324c3843d` chore(deps): bump step-security/harden-runner from 2.20.1 to 2.21.0
* `5b9a8c8b4` chore(deps): bump github/codeql-action/init from 4.37.7 to 4.37.8
* `44088629d` chore(deps): bump github/codeql-action/upload-sarif
* `a17d0cc3c` chore(deps): bump github/codeql-action/analyze from 4.37.7 to 4.37.8
* `84c18ab4a` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `f58c26942` docs(instructions): optimize AI instruction set for SW360
* `1694fb987` chore(api): perf for components and releases
* `117db07f7` chore(deps): bump step-security/harden-runner from 2.20.1 to 2.21.0
* `c3f21985b` chore(deps): bump github/codeql-action/upload-sarif
* `29c42eb09` chore(deps): bump github/codeql-action/analyze from 4.37.6 to 4.37.7
* `11cf9853b` chore(deps): bump github/codeql-action/init from 4.37.6 to 4.37.7
* `67d146005` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `d4c9a2725` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.18.11 to 1.18.12
* `f852374fa` chore(deps): bump docker/setup-buildx-action from 4.2.0 to 4.3.0
* `54660b41d` chore(deps): bump jackson.version from 2.22.1 to 2.22.2
* `dcf218b06` chore(deps): bump com.google.guava:guava from 33.6.0-jre to 33.7.0-jre
* `a8df28cf1` chore(ip): Add missing legal info and docs
* `2bf22a8f4` chore(deps): bump keycloak/keycloak from 26.7.0 to 26.7.1
* `2e0f0f954` chore(deps): bump bouncycastle.version from 1.84 to 1.85
* `2c79223da` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `0cb478acd` chore(deps): bump junit.version from 6.1.2 to 6.1.3
* `004f0a03e` chore(deps): bump keycloak.version from 26.7.0 to 26.7.1
* `96cd3acd4` chore(deps): bump docker/login-action from 4.5.2 to 4.6.0
* `b1c3d7f79` chore(build): revert build branches
* `8d83115a0` chore(release): refactor release search
* `d5bbb0229` chore(RestHelper): remove Collection Sorting
* `a45c91ecd` chore(search): migrate keyword search
* `eca5af0c4` chore(search): migrate remaining methods
* `06c668c65` refactor(search): migrate moderation request search to new infra
* `ddb2062b0` chore(search): make mapSortColumn NonNull
* `7ad843d7d` refactor(obligation): migrate search to new infra
* `6147cea56` refactor(vul): move vulnerability search to new infra
* `4cbfc16ff` chore(docs): Update api documentation for obligation level all case
* `beba674c3` chore(CONTRIBUTING): reword ECA and add TOS
* `5f84777ee` chore(deps): bump github/codeql-action/analyze from 4.37.3 to 4.37.6
* `922040e17` chore(deps): bump step-security/harden-runner from 2.20.0 to 2.20.1
* `0c3893106` chore(deps): bump github/codeql-action/init from 4.37.3 to 4.37.6
* `4f7e42685` chore(deps): bump github/codeql-action/upload-sarif
* `3b7ffa3a6` chore(deps): bump joda-time:joda-time from 2.14.2 to 2.14.3
* `4651c415a` chore(deps): bump ch.qos.logback:logback-classic from 1.6.0 to 1.6.1
* `5d9f5a2b8` chore(deps): bump com.tngtech.archunit:archunit-junit5
* `a67cb1f0b` chore(deps): bump actions/setup-java from 5.6.0 to 5.7.0
* `a9c115e12` chore(deps): bump springdoc-openapi-stater-common.version
* `f65a7939e` chore(security): add missing versions
* `4cc14647c` chore(deps): bump github/codeql-action/upload-sarif
* `0777c8b70` chore(deps): bump docker/login-action from 4.5.0 to 4.5.2
* `2a7cc7ac3` chore(deps): bump com.puppycrawl.tools:checkstyle from 13.8.0 to 13.9.0
* `d7e0db6bd` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `3313b66b1` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `2e49033cd` chore(deps): bump commons-codec:commons-codec from 1.22.0 to 1.22.1
* `2fbe338bd` chore(deps): bump org.apache.maven.plugins:maven-jar-plugin
* `df7102ccc` chore(deps): bump ch.qos.logback:logback-classic from 1.5.38 to 1.6.0
* `95646f298` chore(deps): bump keycloak/keycloak from `2eb3cd3` to `0f198be`

## sw360-20.1.0
This is the next minor release 20.1.0 of SW360. It includes numerous features,
corrections, and improvements over the previous release
[20.0.0](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.0.0)

Highlight of the changes includes:
* **REST API & Search Enhancements:** Added `PATCH /ecc/{releaseId}` with ECC
  status filtering, project detail tab-count APIs, moderation-request search
  support, Lucene score-based search, and search flags for empty BU/tags and
  attachment-author filters on projects.
* **Security, Auth & Access Control:** Unified Bearer authentication, added
  configurable basic auth, expanded `@PreAuthorize` protections, introduced
  multi-issuer JWT support with per-issuer JWK URI overrides, and improved
  trusted-issuer/token handling across REST flows.
* **Exports, Reports & Obligations:** Added CSV/JSON/XML project export formats,
  improved report download/authentication behavior, enabled all-level obligation
  updates, and fixed report and attachment-usage handling for sub-project data.
* **Performance & Scalability:** Removed expensive query paths (including N+1
  and full-scan patterns), added Cloudant connection pooling, and introduced
  pooled singleton Thrift client usage for improved backend efficiency.
* **Vulnerability, Component & Project Workflows:** Enabled vulnerability
  verification flows for security admins, improved vulnerability payload
  controls, added nested-release linking controls, made release state editable,
  and fixed component/project edit and subscription edge cases.
* **Platform, Build & CI Modernization:** Upgraded to Spring Boot 4.x and Spring
  Security 7.x baselines, migrated tests from JUnit 4 to JUnit 6, and continued
  broad dependency/CI/container refreshes (including Keycloak and Docker
  workflow updates).
* **Breaking Changes:** `80e5f495d` (`fix(auth)!: associate user with client`)
  and `5476065c9` (`chore(script)!: revert input in migration script`) introduce
  behavior changes that must be reviewed during upgrades.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> amritkv <er.akverma8@gmail.com>
> Anushree Bondia <anushreebondia@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> creocodes <creo572005@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> rudra-superrr <prabhuchopra@gmail.com>
> Shivani Reddy <shivanireddy783@gmail.com>
> suhas-SHS <suhas.n@siemens-healthineers.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `619090976` feat(moderation): Add tests for search in moderation requests
* `dce24eb7d` feat(search): Add search support for moderation requests
* `e803f66e3` feat(docker): stop download progress at build
* `8335034f6` feat(component): add config flag to enable/disable nested release linking
* `82e649359` feat(couchdb): Cloudant connection pooling
* `24fde1359` feat(search): lucene search by score.
* `57fb0a5bd` feat(ci): use keycloak tag from Dockerfile
* `d40d5ff69` feat(thrift): use connection pooling and singleton
* `e7ba47916` feat(Project): Enable verification of the vulnerabilities for security admin
* `8459b575f` feat(release): making release state editable.

### Corrections
* `b78a13ada` fix(Release): Allow modification of vendor in release
* `c24fa205c` fix(component): restrict the self component in used by components.
* `955be19e4` fix(component): handle NPE for release and component subscription.
* `73a879ff1` fix(rest): restore deprecated 'attachment' request param for backward compatibility
* `48516f6fa` fix(project): allow patch project with MR
* `6d31d1f64` fix(project): handling NPE on license report.
* `9b5207e5b` fix(Search): Search by version  in the advance search
* `c1ec4f607` fix(Attachments): Fixed attachment update
* `9aba43a18` fix(Project): Allowed ampersand character to save exact  as symbol
* `00c8ee323` fix(projects): prevent NPE in releaseIdToUsage
* `6df461de4` fix(tests): Rest test migration junit4 to junit6 cleanup
* `8ab13d635` fix(cd): fix docker setup
* `ff28fc25f` fix(nouveau): add lucene_version to nouveau index
* `095fe46ed` fix(maven): add test scope to junit and mockito
* `c1a4e2c2a` fix(KeyCloak): prevent NPE when LDAP federated user logs in
* `bdccf7bb7` fix(vul): Add releases to vulnerabilities payload only if all details flag is enabled
* `3838ed6b7` fix(docker): fix the API token salt docs
* `21551abda` fix(Project): Fixed vendor selection upon edit
* `896a3ac60` fix(docker): fix location of jwt-keystore.jks
* `cf055eb68` fix(test): fix test cases after auth unification
* `102881053` fix(rest): use SPDX ID as license identifier from admin obligation.
* `0cf7142a5` fix(tests): Migrated misc remaining tests to junit6
* `186237bd5` fix(authserver): Migrated the tests from junit4 to junit6
* `392c36d93` fix(restdoc): Refactored imports and mockito beans to base class
* `89ed14ab5` fix(test): Upgraded restdoc tests from junit4 to junit6
* `56814e608` fix(svm): filter types on get(type, ids)
* `420422fde` fix: Use component-release index for pagination count query to avoid full db scan
* `08f6165c2` fix(test): refactored integration test exe speedup
* `4cc9e3ba8` fix(test): Migrated integration tests from JUnit4 to JUnit6
* `ca7876162` fix(components): fix implementation of Component
* `cb7738acd` fix(config): remove IS_NESTED_RELEASE_ENABLED
* `3e64217dc` fix(vuln): handle unknown component type
* `335d9e809` fix(changelog): remove wrong response code doc
* `36b968387` fix(project): make luceneSearch default true
* `3699ca61b` fix(att): handle null error when no attachments are linked to a release
* `b3399aaf6` fix(lic): create a license if not found in the clx attachment
* `7a33efb61` fix(rest): handle null project clearing state
* `db891c34e` fix(project): save attachmentusage returns 400.
* `85bde957f` fix(Configuration): Combine multiple mail configuration to single and added  mail send for license info download
* `1e796bdc5` fix(project): guard empty release IDs in project count

### Infrastructure
* `af6d549db` chore(deps): bump ossf/scorecard-action from 2.4.3 to 2.4.4
* `ba89a2c89` chore(deps): bump docker/login-action from 4.4.0 to 4.5.0
* `75f9a6208` chore(deps): bump github/codeql-action/analyze from 4.37.1 to 4.37.3
* `ccdbce5be` chore(deps): bump github/codeql-action/init from 4.37.1 to 4.37.3
* `8f6b26bfe` chore(deps): bump actions/checkout from 7.0.0 to 7.0.1
* `f3726e26f` chore(deps): bump com.ibm.cloud:cloudant from 0.10.19 to 0.10.20
* `a586ddd4a` chore(deps): bump ch.qos.logback:logback-classic from 1.5.37 to 1.5.38
* `884453a57` chore(deps): bump com.puppycrawl.tools:checkstyle from 13.7.0 to 13.8.0
* `0fa1abc4a` chore(deps): bump actions/setup-java from 5.5.0 to 5.6.0
* `6deda0905` chore(deps): bump github/codeql-action/init from 4.36.3 to 4.37.1
* `15f9a0d0d` chore(deps): bump actions/cache from 6.0.0 to 6.1.0
* `14ca5605f` chore(deps): bump docker/build-push-action from 7.2.0 to 7.3.0
* `cdb4c9715` chore(deps): bump github/codeql-action/analyze from 4.37.0 to 4.37.1
* `e46961caa` chore(deps): bump junit.version from 6.1.1 to 6.1.2
* `8f5d82cc0` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.18.10 to 1.18.11
* `c32827b57` chore(deps): bump keycloak.version from 26.6.4 to 26.7.0
* `b185c66aa` chore(deps): bump docker/login-action from 4.3.0 to 4.4.0
* `76120d841` chore(deps): bump docker/setup-qemu-action from 4.1.0 to 4.2.0
* `7181bfab5` chore(deps): bump github/codeql-action/analyze from 4.36.3 to 4.37.0
* `2d66c1a61` chore(deps): bump step-security/harden-runner from 2.19.4 to 2.20.0
* `4cdf28697` chore(deps): bump actions/setup-java from 5.4.0 to 5.5.0
* `e789e4434` chore(deps): bump jackson.version from 2.22.0 to 2.22.1
* `bfbe72ce8` chore(deps): bump com.puppycrawl.tools:checkstyle from 13.6.0 to 13.7.0
* `5484cfc92` chore(deps): bump keycloak/keycloak from 26.6.4 to 26.7.0
* `74f09bdc6` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `2dfc08c99` chore(deps): bump ch.qos.logback:logback-classic from 1.5.33 to 1.5.37
* `127b57a04` chore(deps): bump junit.version from 6.1.0 to 6.1.1
* `65eadce53` chore(deps): bump log4j2.version from 2.26.0 to 2.26.1
* `b98c67d94` chore(deps): bump github/codeql-action/init from 4.36.2 to 4.36.3
* `d475d43ba` chore(deps): bump docker/setup-buildx-action from 4.1.0 to 4.2.0
* `3e29553a7` chore(deps): bump keycloak.version from 26.6.3 to 26.6.4
* `8075f1fc7` chore(deps): bump github/codeql-action/analyze from 4.36.2 to 4.36.3
* `9e9616f07` chore(deps): bump docker/login-action from 4.2.0 to 4.3.0
* `a1d061482` chore(deps): bump docker/metadata-action from 6.1.0 to 6.2.0
* `fff00ac23` chore(deps): bump keycloak/keycloak from 26.6.3 to 26.6.4
* `010cedcf0` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `8252c5dc5` chore(deps): bump https://github.com/pylint-dev/pylint
* `97f52fdda` chore(deps): update maven and tomcat images
* `ff34897f9` chore(auth): unify token conversion for rest
* `d85138101` chore(deps): bump com.ibm.cloud:cloudant from 0.10.18 to 0.10.19
* `99911af7c` chore(deps): bump jaxen:jaxen from 2.0.5 to 2.0.6
* `4381300b4` chore(deps): bump org.glassfish.jaxb:jaxb-runtime from 4.0.8 to 4.0.9
* `9c715d9cf` chore(deps): bump spring-restdocs.version from 4.0.0 to 4.0.1
* `eeda8b2d8` chore(deps): bump com.squareup.okhttp3:okhttp-bom from 5.3.2 to 5.4.0
* `36b8945f6` chore(deps): bump actions/cache from 5.0.5 to 6.0.0
* `a91d97bbd` chore(deps): bump actions/setup-java from 5.3.0 to 5.4.0
* `2285eee33` chore(deps): bump keycloak/keycloak from `5fdbf2d` to `9b03307`
* `1b6ae76a6` chore(deps): consolidate dependencies
* `1744d6f9f` chore(deps): bump com.puppycrawl.tools:checkstyle from 13.4.2 to 13.6.0
* `7f981d1b9` chore(deps): bump org.apache.maven.plugins:maven-dependency-plugin
* `3aed63efa` chore(deps): bump actions/checkout from 6.0.3 to 7.0.0
* `1c13f2dde` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `251580220` chore(deps): bump actions/setup-java from 5.2.0 to 5.3.0
* `40e1e0c72` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `99340141f` chore(deps): bump org.jacoco:jacoco-maven-plugin from 0.8.14 to 0.8.15
* `e5f155b27` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `5718a27e7` chore(deps): bump spring-boot.version from 4.0.6 to 4.1.0
* `375baea49` chore(deps): bump spring-security.version from 7.0.5 to 7.1.0
* `2393b24c0` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `a4de8c758` chore(deps): bump springframework.version from 7.0.7 to 7.0.8
* `de9a80613` chore(deps): bump com.fasterxml.jackson.core:jackson-annotations
* `823026c91` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.18.8 to 1.18.10
* `868ab2da5` chore(deps): bump actions/checkout from 6.0.2 to 6.0.3
* `2c9a6efe3` chore(deps): bump github/codeql-action from 4.36.0 to 4.36.2
* `ac4090c7a` chore(deps): bump keycloak/keycloak from 26.6.2 to 26.6.3
* `0593c6e06` chore(deps): bump jaxen:jaxen from 2.0.3 to 2.0.5
* `fc61e020e` chore(deps): bump jackson.version from 2.21.3 to 2.22.0
* `7df50c3cd` chore(deps): bump keycloak.version from 26.6.2 to 26.6.3
* `73eeaa6d3` docs(swagger): add response docs for cache admin and changelog
* `37374f156` build(deps): replace deprecated overwrite param
* `3e69f7119` chore(deps): bump docker/login-action from 4.1.0 to 4.2.0
* `1269fefa8` chore(action): add version comment
* `07b800652` chore(deps): bump docker/setup-qemu-action from 4.0.0 to 4.1.0
* `03a5655be` chore(deps): bump docker/setup-buildx-action from 4.0.0 to 4.1.0
* `3557c169e` chore(deps): bump docker/metadata-action from 6.0.0 to 6.1.0
* `43577f3b5` chore(deps): bump github/codeql-action from 4.35.5 to 4.36.0
* `41fa2cd61` chore(deps-dev): bump com.diffplug.spotless:spotless-maven-plugin
* `5aedeaff8` chore(deps): bump keycloak/keycloak from `5afd404` to `f9ba7b2`
* `eae95e518` chore(deps): bump ch.qos.logback:logback-classic from 1.5.32 to 1.5.33
* `7a75c5d5d` chore(deps): bump org.ow2.asm.version from 9.10 to 9.10.1
* `3d7bca20b` chore(deps): bump com.ibm.cloud:cloudant from 0.10.17 to 0.10.18
* `07e4d5057` chore(deps): bump org.json:json from 20251224 to 20260522
* `5476065c9` chore(script)!: revert input in migration script

## sw360-20.1.0-rc-2
This is the second release candidate for SW360 in the line of the next minor
release version 20.1.0 of SW360. The candidate includes numerous features,
corrections, and improvements over the previous release
[20.1.0-rc-1](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.1.0-rc-1)

This release serves as a preview of the upcoming minor version 20.1.0 for
testing and should not be used in production environments.

Highlight of the changes includes:
* **Authentication & Authorization:** Added multi-issuer JWT support with a
  per-issuer `jwk-set-uri` override, accepted JWTs from trusted issuers, wired
  `JWT_KEYSTORE`, returned the plaintext `client_secret` once on creation, and
  associated each OAuth client with its owning user (**breaking change**,
  see `fix(auth)!: associate user with client`).
* **REST API Enhancements:** Added an `attachmentAuthor` filter on
  `GET /projects`, manual scheduler-trigger APIs with scheduler refactoring,
  authenticated report download links, and search flags for empty BU and empty
  tags on projects.
* **Obligations & Reports:** Allowed updating obligations of all levels at once,
  and RFC 5987-encoded the `Content-Disposition` filename in report downloads.
* **SVM Integration:** Optimized SW360 & SVM delta synchronization and
  simplified the SVM delta sync configuration.
* **Build & CI:** Added Spotless as a Maven plugin, required Maven 3.9,
  added a GitHub Actions step summary, and many dependencies bumped via
  Dependabot.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> ADITYA-CODE-SOURCE <adityavishe67@gmail.com>
> amritkv <er.akverma8@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> developharsh <harsh237hk@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> rudra-superrr <prabhuchopra@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `df2a49e5c` feat: add batch summary endpoint for release lookups
* `c23ea8d66` feat(authorization): support multi-issuers
* `f06255f34` feat(rest): add attachmentAuthor filter parameter to GET /projects endpoint
* `ef7fa8a47` feat(rest): per-issuer jwk-set-uri override
* `6865f9a4f` feat(Scheduler): Added api to  manually  trigger the  schedulers and refactor the apis
* `8e09f74f3` feat(SVM): Optimize the sync between SW360 and SVM
* `9ad41c460` feat(report): authenticating the report download link.
* `884002335` feat(search): flag to search empty tags in projects
* `a685a9ffc` feat(search): flag to search empty bu in projects

### Corrections
* `a23a010d4` fix(components): prevent duplicate components by name only, case insensitive
* `4f8967a08` fix(rest): fetch sub-project attachment usages for LicenseInfo report
* `2f70346b4` fix(project): show transitive sub-project releases in licenseClearing and attachmentUsage endpoints
* `fe216246b` fix(report): RFC 5987 encode Content-Disposition filename and reduce debug log verbosity
* `ec7903049` fix(obligations): add functionality to update obligations of all levels
* `3bb28a0aa` fix(pom): require maven 3.9 needed
* `10102bec5` fix(lucene): remove leading wildcard configuration since Nouveau does not support it.
* `bc2eab4ff` fix(docker): wire JWT_KEYSTORE and key
* `ea6fa51a4` fix(auth): persist JWT signing key from keystore
* `2ab7ffadf` fix(rest): preserve user roles, enforcing scope
* `faa394244` fix(rest): accept JWTs from trusted issuers
* `d258e0a66` fix(auth): accept JWT token from frontend
* `80e5f495d` fix(auth)!: associate user with client
* `8b60c44ab` fix(auth): return plaintext client_secret once
* `533876e03` fix(cloudant): set URL before anything else
* `d65cd86fa` fix(obligations): add obligations of status deferred to parent project to all obligations endpoint
* `30354026e` fix(DBConnector): prevent NPE in getDistinctSortedStringKeys

### Infrastructure
* `ba641d2f4` chore(vulnerability): guards against NPE
* `e220f7ecf` perf(DB): use singleton for design and indexes
* `c95528d34` chore(spotless): add spotless as a plugin
* `77aead739` chore(deps): bump org.junit.platform:junit-platform-launcher
* `25537a451` chore(deps): bump junit.version from 6.0.3 to 6.1.0
* `ed4e8926f` chore(deps): bump step-security/harden-runner from 2.19.3 to 2.19.4
* `106c4030d` chore(deps): bump keycloak.version from 26.6.1 to 26.6.2
* `53235a988` chore(deps): bump docker/build-push-action from 7.1.0 to 7.2.0
* `751146e6a` chore(deps): bump github/codeql-action from 4.35.4 to 4.35.5
* `a1c956fbb` chore(deps): bump keycloak/keycloak from 26.6.1 to 26.6.2
* `b93cc55f6` chore(deps-dev): bump org.apache.maven.plugins:maven-enforcer-plugin
* `19e5329b3` perf(obligation): optimize the steams
* `86333ea78` chore(deps): bump com.google.code.gson:gson from 2.13.2 to 2.14.0
* `a71baccf3` chore(deps-dev): bump io.github.git-commit-id:git-commit-id-maven-plugin
* `fbe707f18` chore(deps): bump commons-cli:commons-cli from 1.10.0 to 1.11.0
* `cce7dafa3` chore(deps): bump org.mockito:mockito-core from 5.21.0 to 5.23.0
* `42b794e32` chore(deps): bump org.json:json from 20250517 to 20251224
* `d56c59d00` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `e9991b30c` chore(deps): bump ch.qos.logback:logback-classic from 1.5.18 to 1.5.32
* `50e4e71a9` chore(deps): bump jakarta.xml.bind:jakarta.xml.bind-api
* `ad653f2f5` chore(deps): bump org.spdx:java-spdx-library from 2.0.2 to 2.0.3
* `4cb50dd26` chore(deps): bump org.projectlombok:lombok from 1.18.38 to 1.18.46
* `4964d11dc` chore(deps): bump org.apache.maven.plugins:maven-resources-plugin
* `ba18507ec` chore(deps): bump org.jboss.logging:jboss-logging
* `d80f0fd8d` chore(deps): bump jaxen:jaxen from 2.0.0 to 2.0.3
* `a6a95b111` chore(deps): bump commons-io:commons-io from 2.20.0 to 2.22.0
* `835dda3e4` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `05ca948c8` chore(deps): bump org.jetbrains:annotations from 26.0.2-1 to 26.1.0
* `5933a825a` chore(deps): bump joda-time:joda-time from 2.14.0 to 2.14.2
* `b5eb5734b` chore(deps-dev): bump org.apache.maven.plugins:maven-assembly-plugin
* `81f032588` chore(deps-dev): bump org.codehaus.mojo:versions-maven-plugin
* `a6e9f835b` chore(deps): bump org.owasp.encoder:encoder from 1.3.1 to 1.4.0
* `5bd330001` chore(deps): bump org.jacoco:jacoco-maven-plugin from 0.8.13 to 0.8.14
* `aba0ea009` chore(deps-dev): bump org.apache.maven.plugins:maven-war-plugin
* `e12613460` chore(deps): bump log4j2.version from 2.25.4 to 2.26.0
* `8c2bd8c5a` chore(deps): bump org.ow2.asm.version from 9.9.1 to 9.10
* `5ba4da017` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.17.8 to 1.18.8
* `72a4910ee` chore(deps): bump org.wiremock:wiremock-standalone from 3.13.1 to 3.13.2
* `c00bb0674` chore(deps): bump org.glassfish.jaxb:jaxb-runtime from 4.0.6 to 4.0.8
* `e77e2920b` chore(deps): bump step-security/harden-runner from 2.19.1 to 2.19.3
* `400e2b7d7` chore(deps): bump actions/dependency-review-action from 4.9.0 to 5.0.0
* `e9bfa51c2` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `dcdda3c64` chore(deps): bump com.google.guava:guava from 33.5.0-jre to 33.6.0-jre
* `59e398084` chore(deps): bump slf4j.version from 2.0.17 to 2.0.18
* `c490401cd` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `1d94b6814` chore(deps): bump commons-codec:commons-codec from 1.20.0 to 1.22.0
* `70db3d143` chore(rest): remove unused spring properties
* `be2726522` chore(auth): align JWT keystore helper scripts
* `e2914b5ec` chore(docker): sync docker with actual config
* `ec56521b0` refactor(svm): simplify SVM delta sync config
* `1a4c392b4` chore(ci): Added github step summary

## sw360-20.1.0-rc-1
This is the first release candidate for SW360 in the line of the next minor
release version 20.1.0 of SW360. The candidate includes numerous features,
corrections, and improvements over the previous release
[20.0.0](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.0.0)

This release serves as a preview of the upcoming minor version 20.1.0 for
testing and should not be used in production environments.

Highlight of the changes includes:
* **REST API Enhancements:** Added `PATCH /ecc/{releaseId}` with ECC status
  filtering, file-based caching for the releases endpoint, and a project detail
  tab pill-count endpoint with updated response structure.
* **Export Improvements:** Extended project report export options with CSV,
  JSON, and XML formats in addition to spreadsheet output.
* **Security Hardening:** Added `@PreAuthorize` guards to license and
  attachment admin endpoints, strengthened authentication/authorization paths,
  sanitized attachment filenames to prevent path traversal, and hardened
  CORS/CSP behavior including Swagger CSP fixes. This release also allows
  disabling of basic auth and unifies Bearer token authentication across the
  board.
* **Performance Optimizations:** Removed an N+1 package query by release IDs,
  improved LicenseInfo cache lookup from O(n) to O(1), and switched
  license-type usage counting to an indexed CouchDB view.
* **Keycloak Provider Packaging:** Consolidated provider packaging via shading,
  reduced provider artifacts to 3 jars, lowered classpath conflicts, and
  improved Keycloak startup time.
* **Framework Upgrades:** Upgraded runtime and security baselines to Spring
  Boot 4.x and Spring Security 7.x, and migrated tests from JUnit 4 to JUnit 5.
* **Bug Fixes:** Resolved thread-safety issues in `ProjectDatabaseHandler` and
  department import scheduling, fixed resource leaks across streams and Thrift
  clients, and improved HTTP error mapping for 404/403/409 paths.
* **Container & CI:** Added Sigstore/Cosign image signing in CD and published
  JaCoCo coverage reports as CI artifacts.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> aaryan359 <aaryanmeena96@gmail.com>
> Abhay349 <pandeyabhay967@gmail.com>
> Aditya Vishe <adityavishe67@gmail.com>
> afsahsyeda <afsah.syeda@siemens-healthineers.com>
> Agastya Kataria <katariaa@tcd.ie>
> Alex <alextanzhao22@gmail.com>
> Aman-Cool <aman017102007@gmail.com>
> amritkv <er.akverma8@gmail.com>
> Bhawani Shanker Sharma <bhawanishanker2005@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> developharsh <harsh237hk@gmail.com>
> Elbialy0 <mahmoudelbialy109@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> himanshu07gupta <himanshu29gupta0703@gmail.com>
> Kareem74x <kareemmostafa74x@gmail.com>
> Kaushlendra Pratap <kaushlendra-pratap.singh@siemens.com>
> Keerthi B L <keerthi.bl@siemens.com>
> Mahmoud Abdulmawlaa <m.elbaadishy@gmail.com>
> manhuu14 <umanhuu@gmail.com>
> Nikesh Kumar <kumar.nikesh@siemens.com>
> Priya Sharma <priyasharma1001a@gmail.com>
> rudra-superrr <prabhuchopra@gmail.com>
> Sandip Mandal <sandipsmmandal02@gmail.com>
> Shivamrut <gshivamrut@gmail.com>
> Suhyeon Park <ssantta999@gmail.com>
> Sushant Kumar <sushant.kumar@siemens-healthineers.com>
> Uddeshya <srivastavauddeshya98@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `a1468ca38` feat(security): unify Bearer auth
* `8e2ff4f02` feat(security): make basic auth configurable
* `c938d39a2` feat(UI): Add expand/collapse functionality for projects with sub-projects
* `9fb25453d` feat(rest): unify authentication authorities
* `c3f4c6762` feat(ci): upload JaCoCo reports to artifacts
* `c8a7811c9` feat(rest): add PATCH /ecc/{releaseId} and eccStatus filter to GET /ecc
* `552804a36` feat(release): catch and log exception silently
* `3a02df85d` feat(Component): Added pagination and sorting  for release overview in components
* `fe17994e3` feat(projects): get sorted groups
* `fba763c5a` feat(project-pill): simplify code
* `c8803e5b9` feat(project): enhance project detail tab counts with new response structure and tests
* `c3f4576da` feat(project): add endpoint and tests for project detail tab pill counts
* `c473c1db9` feat(cd): sign container images
* `00a0e04f1` feat(cache): update default cache directory
* `06a7fb602` feat(rest): add file-based API response cache for releases endpoint
* `c6edadfe7` feat(export): add CSV, JSON, XML export formats for project reports
* `b92b07274` feat(keycloak): update old README.md
* `014c57440` feat(kc-tf): add helper script to migrate tokens
* `3cfdb9590` feat(thrift): add build dependencies

### Corrections
* `2236df6c1` fix(csrf): enable and document CSRF
* `7f7eb90c7` Fix(Rest): Added code to fix exactmatch search if name is case-insensitive
* `3d7b9121e` fix(users): revert default behavior
* `85bd7d11a` fix(rest): Added code to filter user based on givenname lastname emailid.
* `5d3913d23` fix(docs): fix docker application template
* `fc4e4045e` fix(rest): register JwtAuthenticationProvider
* `eb694593a` fix(rest): allow /api root read for READ tokens
* `bdfaa110f` fix(rest): handle broken pipe gracefully
* `7b99a4d15` fix(backend): prevent thread blocking in scheduler
* `22780de39` fix(backend): upgrade SVM client, add custom JKS
* `57786ed2b` fix(user): catch Runtime error of unknown user
* `bc8d31677` fix(ExportSpreadsheet): Fixed export spreadsheet in project with search results
* `4eaf7ac4d` fix(changelog): fix timestamp format to show just the date
* `0c953166e` fix(keycloak): gson dependency issue.
* `5596befa2` fix(surefire): fix args and mockito jar path
* `a19247a36` fix(test): remove System.out and System.err
* `643094cac` fix(changelog): add sorting by change timestamp in changelog
* `ded8aa233` fix(rest): use BadRequestClientException instead of RuntimeException
* `98d5daddd` fix(rest): correct status code, improve error messages, add test
* `2c1e30d09` fix(rest): return 500 instead of 200 on license update failure
* `8a127bb4d` fix(rest): Preserve 404/403 and others when mapping controller exceptions
* `7f1347d59` fix(rest): extract PasswordEncoder config to fix circular dependency
* `7029ef920` fix(rest): filter license obligations by project release main...
* `dfbd81a4a` fix(Rest) : Backend API for All Obligation Tab
* `0ff1aa515` fix(UserHandler): fix compiler symbol not found
* `3568c988e` fix: Prevent externalId overwrite in getByEmailOrExternalId
* `5c90f3a57` fix(users): :Update differing externalId in getByEmailOrExternalId
* `75e5aaf89` fix(http-support): implement native file request body support
* `3b812a63f` fix(http-support): correct native request builder URI/body/header semantics
* `3a4ce2737` fix(security): add @PreAuthorize ADMIN check to AttachmentCleanUpController
* `ec5eba472` fix(base): remove duplicate @PreAuthorize annotation from ScheduleAdminController
* `6b223609f` fix(rest): Add missing @PreAuthorize annotations on license endpoints
* `813381a34` fix(css): fix code scanning alert no. 96
* `ebd497894` fix(css): fix code scanning alert no. 95
* `cf2f6a365` fix(rest): prevent empty email backend queries
* `ac6add4c9` fix(rest): migrate custom serializers to Jackson 3
* `64e4a15d5` fix(rest): update CSP configuration for swagger
* `e44954bf2` fix(LicenseInfo): use SPDX ID for obligation-to-license mapping
* `41fa5997f` fix(rest): harden headers and fix CORS origin
* `787b5aa7f` fix(rest): add detailed exception handling for patchClearingRequest
* `f7ab7bf36` fix(vul): hande not found exceptions for loading releases/candidates while fetching vulnerabilities
* `1701644b9` fix(backend): fix thread safety in ProjectDatabaseHandler
* `d466912dd` fix(licenseinfo): accumulate all obligations per license in DOCX report
* `687ca811c` fix(db): csv-reader resource leak in UserDatabaseHandler
* `4a84ee580` fix(vmcomponents): resource leak in svmutils
* `9f3ab07b8` fix(rest): avoid NPE on JWKS API-token auth when user or OIDC client metadata is missing
* `068c3c667` fix(docker): use tag name and sha for dependabot
* `806f15ee6` fix(rest): restricting modification of fields.
* `d2329d341` fix(fossology): revert clearing state on upload/scan trigger failure
* `048faa2d9` fix(backend): add SLF4J provider to backend WARs
* `f23134295` fix: corrected the pagination counts for vendor search
* `76a1bf898` fix(thrift): add sudo in thrift docker build stage
* `371ac33fc` fix(rest): validate department log date as yyyy-MM-dd before Thrift call
* `102c10692` fix(release): check set for NPE
* `a947e0228` fix(rest): resolve Authorization header lookup via servlet getHeader
* `2020b2d44` fix(rest): sanitize filename in addAttachment to prevent path traversal
* `f34128ed6` fix(release-service): ensure proper lock handling in Fossology process
* `1c79fa170` fix(http-support): make NewHttpClientImpl.execute non-blocking
* `1835e799c` fix(licenseinfo): Fix project clearing report issues
* `b57ec9665` fix(user): prevent permanent import lockout on unchecked exceptions...
* `46699bfc8` fix(projects): fix NPE and Thrift client leak in attachment usage inheritance
* `b33414e4a` fix(jwt): remove nbf claim which is optional in kc
* `45c5c6265` fix(project): reduce memory consumption by using optimized CouchDB view for project cache
* `eb1c46bdd` fix(schedule): follow deploy.name pattern
* `4fb3f28e7` fix(rest): fix NPEs and missing security annotation in ProjectController
* `c2c08674d` fix(keycloak): add missing sl4j deps
* `6f2c37c5c` fix(license): Improve exception handling
* `e3f484f31` fix(attachment): Restrict access to security user.
* `f381c05ce` fix(sbom): exclude component main licenses from release license aggregation
* `44e7eeae6` fix(rest): prevent IndexOutOfBoundsException for out-of-range pagination
* `f6b5154d4` fix(logging): correct spelling of occured to occurred in log messages
* `480635f01` fix(component): close FileInputStream in uploadAttachment
* `d32f3e0d8` fix(rest): handle DUPLICATE status in updateProjectForAttachment
* `d04bf0678` fix(rest): return 409 Conflict on duplicate name/version for release,...
* `f712b5b60` fix(cyclonedx): count validation failures in compImportErrorCount
* `4be5409fb` fix: report errors instead of unconditional SUCCESS in CycloneDX SBOM import
* `b65b700a4` fix(sorting): use natural version ordering instead of lexicographic
* `4c5e0aceb` fix(http-support): return null for missing native response headers
* `e5208792e` fix(cyclonedx): use full createRelease overload to preserve metadata
* `98c91155d` fix(rest): avoid NPE in obligation Boolean filter
* `931b19f12` fix(component): fix unreachable forceDelete logic in deleteComponent
* `810532bb1` fix(REST): Remove extra brackets from embedded attachment response
* `788bcb41c` fix(clearingrequest): surface CR cleanup failure in response body
* `e56fb73b3` fix(rest): delete clearing request only after project deletion succeeds
* `db12fd524` fix(rest):  Fixed typo in Sw360AuthorizationServerConfiguration
* `dd5bfeb8f` fix(report): fix the file traversal path vulnerability.
* `0aba60c36` fix(compile): fix annotation processing for lombok
* `8c5d1190e` fix(test): align JUnit 5 and resolve WireMock
* `3d554fd96` fix(junit): upgrade to JUnit5
* `86e578885` fix(Rest) : Acknowledgement missing from ReadmeOSS for license with same name
* `f8e63854d` fix(keycloak-tf): fix client_id for null

### Infrastructure
* `5211c4beb` chore(codeowners): add @rudra-superrr as CODEOWNERS
* `6f163c6d2` chore(deps): bump org.cyclonedx:cyclonedx-core-java
* `615c8bf1c` chore(deps): bump keycloak/keycloak from `26ae264` to `dea2640`
* `deac05e7d` chore(deps): bump com.puppycrawl.tools:checkstyle from 10.21.4 to 13.4.2
* `fcb56e4a3` chore(deps): bump sigstore/cosign-installer from 4.1.1 to 4.1.2
* `9a3eaf3de` chore(deps): bump step-security/harden-runner from 2.19.0 to 2.19.1
* `31d82a4d1` chore(deps): bump github/codeql-action from 4.35.2 to 4.35.4
* `1135f0fa6` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `acc1b9576` chore(deps): bump poi.version from 5.5.0 to 5.5.1
* `92bcc6777` chore(deps): bump org.apache.maven.plugins:maven-shade-plugin
* `37492c950` chore(deps): bump com.ibm.cloud:cloudant from 0.10.16 to 0.10.17
* `584862469` chore(deps): bump com.jayway.jsonpath:json-path from 2.10.0 to 3.0.0
* `88604afe5` chore(deps): bump jackson.version from 2.21.1 to 2.21.3
* `532965928` chore(deps): bump webiny/action-conventional-commits from 1.3.1 to 1.4.2
* `ccd3dbf24` chore(deps): bump com.tngtech.archunit:archunit-junit5
* `a21a4e52b` chore(deps): bump spring-boot.version from 4.0.5 to 4.0.6
* `94f80ea33` chore(rest): add visible-for-testing comment and note @Value limitation in test
* `357f16d4a` test(rest): add service-level unit test and fix controller test for license update failure
* `898bf57aa` chore(rest): avoid extra object by injecting shared PasswordEncoder in auth server
* `4050c1e3a` chore(rest): removed the unused logger in ResourceServerConfiguration
* `a6daf8b6c` test(licenseinfo): add edge-case test coverage for CLIParser
* `dcf63aae5` chore(resource): implement review comments
* `51043fe4d` chore(deps): bump springframework.version from 7.0.6 to 7.0.7
* `3c8a7daed` chore(deps): bump httpcore5.version from 5.3.6 to 5.4.2
* `2746ebbd4` chore(deps): bump org.springframework.security:spring-security-core
* `8d93886c9` chore(deps): bump step-security/harden-runner from 2.18.0 to 2.19.0
* `8f38fe218` chore(deps): bump org.apache.maven.plugins:maven-compiler-plugin
* `316d30b6a` chore(deps): bump org.apache.maven.plugins:maven-source-plugin
* `f4c812213` chore(deps): bump keycloak/keycloak from 26.6.0 to 26.6.1
* `d2aee4458` chore(deps): bump docker/build-push-action from 7.0.0 to 7.1.0
* `b14bd6d56` chore(deps): bump actions/cache from 5.0.4 to 5.0.5
* `17745d429` chore(deps): bump github/codeql-action from 4.35.1 to 4.35.2
* `bac88c4ff` chore(deps): bump keycloak.version from 26.5.6 to 26.6.1
* `2cb98abb6` chore(deps): bump actions/upload-artifact from 7.0.0 to 7.0.1
* `09bf98f75` chore(deps): bump step-security/harden-runner from 2.17.0 to 2.18.0
* `4f53c8670` chore(deps): bump springdoc-openapi-stater-common.version
* `0d7c9e141` test(rest): enhance ArchUnit tests with dependency governance and resource management rules
* `060b574ef` refactor(jackson): reuse mixin registrations
* `5b3ae5e91` chore(deps): upgrade to Spring Boot 4.x and Spring Security 7.x
* `d3050e8bb` test(rest): add ArchUnit tests for SW360 REST architecture
* `cec129ade` chore(deps): bump keycloak/keycloak from `45ae201` to `b0e5dbc`
* `d5a1f5b2b` chore(deps): bump org.apache.logging.log4j:log4j-core
* `4efe3a84f` chore(deps): bump step-security/harden-runner from 2.16.1 to 2.17.0
* `86d138560` chore(deps): bump org.apache.maven.plugins:maven-dependency-plugin
* `d2b279120` refactor(resource): refactor resource-server
* `5ad1329b8` chore(fossology): simplify FossologyHandler
* `acfb91a7b` test(fossology): add unit tests for FossologyHandler to validate preconditions
* `4584a5fbe` perf(licenseinfo): fix O(n) cache lookup to use O(1) direct access
* `9ed7f04c0` perf(packages): eliminate N+1 query problem in getPackagesByReleaseIds
* `f9d5a2189` test(licenses): add test coverage for LicenseHandler methods
* `7705870b0` chore(docs/swagger): add OpenAPI annotations for ComponentController
* `ceec3d08f` chore(keycloak): common code to keycloak-common
* `276506c8d` chore(keycloak): shared shaded common library
* `e0595383b` chore(keycloak): prevent dependency split
* `6659cf96a` test(sbom): add tests to prevent component license leakage
* `956ee7e09` perf(license): optimize getLicenseTypeUsageCount to use database view...
* `6d20f2d7d` refactor: replace printStackTrace with logger
* `4793d5509` refactor(backend) : extract persistence logic in LicenseDatabaseHandler
* `5c018017d` refactor(wsimport): improve duplicate releaseId logging in ThriftUploader
* `8a31ff682` chore(deps): bump spring-boot from 3.5.3 to 3.5.12
* `52fd56e17` test(warning): suppress repetitive log msgs
* `536347327` chore(osgi): remove unused osgi code and flags
* `f50b3c091` chore(pom): housekeeping moving to parent
* `2bf538f34` chore(okhttp): update to 5.3.2
* `a4af101fa` chore(deps): bump com.squareup.okhttp3:okhttp from 4.12.0 to 5.0.0
* `f20c0a97a` chore(deps): bump https://github.com/gitleaks/gitleaks
* `1ec5e2185` chore(deps): bump org.codehaus.plexus:plexus-utils from 4.0.2 to 4.0.3
* `93b1f9484` chore(deps): bump step-security/harden-runner from 2.16.0 to 2.16.1
* `4cb4678ce` chore(deps): bump github/codeql-action from 4.33.0 to 4.35.1
* `6e41dbaf4` chore(deps): bump docker/login-action from 4.0.0 to 4.1.0
* `6f3a13d92` chore(deps): update version comment
* `5a84c16b4` chore(deps): bump keycloak/keycloak from `8d44614` to `45ae201`
* `955875e50` chore(tf): make idp alias as variable
* `0c1bacac0` chore(deps): bump org.keycloak:keycloak-model-jpa from 26.5.2 to 26.5.6

## sw360-20.0.0
We are proud to announce the release of SW360 version 20.0.0. This major release
brings significant architectural changes, security enhancements, and performance
improvements over the 19.2.x series. The most notable update in this version is
the removal of the Liferay UI; the SW360 backend is now fully decoupled, and
users must set up the new Next.js-based frontend from the
[eclipse-sw360/sw360-frontend](https://github.com/eclipse-sw360/sw360-frontend)
repository.

Highlight of the changes in this version includes:
* **Frontend Decoupling:** Complete removal of the legacy Liferay UI,
  introducing a standalone backend with expanded endpoints to support the new
  Next.js frontend.
* **Security Improvements:** Addressed multiple vulnerabilities including XXE
  and path traversal, added XSS protection headers, and reinforced endpoint
  security.
* **API & Documentation:** Introduced extensive OpenAPI documentation and
  implemented robust pagination under the hood.
* **User & Identity Management:** Enhanced Keycloak user synchronization with
  CouchDB, and added batch processing.
* **Performance & Stability:** Implemented database-side pagination, optimized
  memory usage, and improved indexing and search speeds.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Aashish Jha <aashishjha1107@gmail.com>
> Abhay349 <pandeyabhay967@gmail.com>
> Achal Jhawar <35405812+achaljhawar@users.noreply.github.com>
> Aditya Vishe <adityavishe67@gmail.com>
> afsahsyeda <afsah.syeda@siemens-healthineers.com>
> airajena <airajena0@gmail.com>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Alex <alextanzhao22@gmail.com>
> Ali <aligadallah14@gmail.com>
> Aman-Cool <aman017102007@gmail.com>
> amritkv <er.akverma8@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> drockparashar <pranshu007parashar@gmail.com>
> Elbialy0 <mahmoudelbialy109@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> harshdeveloper21 <harsh237hk@gmail.com>
> harshitg927 <121371860+harshitg927@users.noreply.github.com>
> Helio Chissini de Castro <dev@heliocastro.info>
> himanshu07gupta <himanshu29gupta0703@gmail.com>
> Himanshu A Garode <himanshu2006garode@gmail.com>
> Hritik Raj <hritik23154049@akgec.ac.in>
> Kareem74x <kareemmostafa74x@gmail.com>
> Kaushlendra Pratap <kaushlendra-pratap.singh@siemens.com>
> Keerthi B L <keerthi.bl@siemens.com>
> Mahmoud Abdulmawlaa <m.elbaadishy@gmail.com>
> Matthew Pappas <matteopappas@gmail.com>
> Md Ali <mdali620563@gmail.com>
> Mohamed Hanafy <mohamed.hanfy.dev@outlook.com>
> naitikk31 <DARJINAITIK7@GMAIL.COM>
> Nikesh Kumar <kumar.nikesh@siemens.com>
> pranayh24 <pranayheda24@gmail.com>
> Prathmesh <dhoneprathmesh72@gmail.com>
> Priya Sharma <priyasharma1001a@gmail.com>
> Rajnish Kumar <22it3036@rgipt.ac.in>
> RITANKAR SAHA <ritankar.saha786@gmail.com>
> rohit <brohit11544@gmail.com>
> Rudra Chopra <prabhuchopra@gmail.com>
> saiteja-in <vurukondasaiteja13@gmail.com>
> Sameed Ahmad <sameed.ahmad@siemens-healthineers.com>
> Sandip Mandal <sandipsmmandal02@gmail.com>
> Sathwik Hejamady Bhat <sathwikhbhat@gmail.com>
> sathwik-y <sathwik.yellapragada@gmail.com>
> Shivamrut <gshivamrut@gmail.com>
> Suhas2109 <suhas.n@siemens-healthineers.com>
> suvrat1629 <suvrat1629@gmail.com>
> Taanvi Khevaria <149520227+taanvi2205@users.noreply.github.com>
> tanwar-div <tanwarkheritalwana@gmail.com>
> VanKhanhAnny <arianne.dangvankhanh@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `7d37bb9b8` feat(version): update /version endpoint

### Corrections
* `ba842fcaa` fix(UI): The Linked Packages is not appearing in the project
  details page, even though packages are linked to the project.
* `29af0f8fb` fix(Release): merge release issue fixed.

### Infrastructure
* `924ca4397` chore(lang): remove old README_LANG.md

## sw360-20.0.0-rc-2
This is the second release candidate for SW360 in the line of next major release
version 20.0.0 of SW360. The candidate includes numerous features, corrections,
and improvements over the previous release
[20.0.0-rc-1](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.0.0-rc-1)

This release serves as a preview of the upcoming major version 20.0.0 for
testing and should not be used in production environments.

Highlight of the changes includes:
* **Security Enhancements:** Addressed XXE vulnerabilities in parsers, fixed
  header injection issues, added XSS protection headers, and reinforced endpoint security.
* **API & Documentation:** Expanded OpenAPI documentation across multiple core controllers.
* **Performance & Stability:** Optimize memory usage with static client reuse.
* **Infrastructure:** Updated container infrastructure for v20 and improve CI checks.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Abhay349 <pandeyabhay967@gmail.com>
> ADITYA-CODE-SOURCE <adityavishe67@gmail.com>
> afsahsyeda <afsah.syeda@siemens-healthineers.com>
> Alex <alextanzhao22@gmail.com>
> Ali <aligadallah14@gmail.com>
> Aman-Cool <aman017102007@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> Dearsh Oberoi <oberoidearsh@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> Elbialy0 <mahmoudelbialy109@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> harshdeveloper21 <harsh237hk@gmail.com>
> himanshu07gupta <himanshu29gupta0703@gmail.com>
> Kareem74x <kareemmostafa74x@gmail.com>
> Keerthi B L <keerthi.bl@siemens.com>
> Mahmoud Abdulmawlaa <m.elbaadishy@gmail.com>
> Matthew Pappas <matteopappas@gmail.com>
> Nikesh Kumar <kumar.nikesh@siemens.com>
> Prathmesh <dhoneprathmesh72@gmail.com>
> Priya Sharma <priyasharma1001a@gmail.com>
> rudra-superrr <prabhuchopra@gmail.com>
> saiteja-in <vurukondasaiteja13@gmail.com>
> Sandip Mandal <sandipsmmandal02@gmail.com>
> Shivamrut <gshivamrut@gmail.com>
> VanKhanhAnny <arianne.dangvankhanh@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `a3b728052` feat(attachments): add test for attachment service
* `064862f46` feat(agents): add AGENTS.md ref existing doc
* `857e32f78` feat(vmprocess): add shutdown hook to close thread
* `3ad882f4a` feat(container): add steps for keycloak image
* `5ff8538df` feat(container): update container for version 20
* `fba2f20ff` feat(Project): Handle case sensitive for export spreadsheet
* `2982f9d65` feat(checkstyle): add Checkstyle configuration
* `187b7b068` feat(http-support): implement file upload method in NewRequestBodyBuilderImpl
* `18c916a29` feat(AttachmentUsages): Save existing attachment usages of sub-project at parent project level
* `e1180015e` feat(Email): Enhancement of e-mail notifications for updation of project
* `31d4b31f1` feat(licenseInfo): Normalise license text and optimise performance

### Corrections
* `3597da377` fix(clearingteam): Add clearing team to project api responses
* `8702d8c43` fix(docker): correct runtime startup configuration Refs: #3945 Signed-off-by: VanKhanhAnny <arianne.dangvankhanh@gmail.com>
* `8ac24b639` fix(rest): close streams and temp files in attachment bundle download
* `021dff813` fix(rest): prevent NPE in vulnerability tracking sorting and clean error message
* `bd3a16194` fix(report): respect withSubProject semantics for licenseInfo
* `7e8dd3413` fix: XXE vulnerability in SPDX parser
* `09cecb788` fix(license): include timestamp in backup filename
* `9a7acdb57` fix(nouveau): add ConflictException retry to putNouveauDesignDocument
* `ada574770` fix(datahandler): add ConflictException retry to putDesignDocument
* `342df4f9c` fix(attachmentUsages): fix null owner corruption and infinite recursion in sub-project inheritance
* `f7786d1c2` fix(attachment): urlencode filename to get
* `d3ed1ce48` fix(project): ClearingTeam is a string, not user
* `1acec288d` fix(Docker): add missing runtime dependency
* `ecbac4f45` fix(release): fix test of attach field in merge
* `bdac2d5f7` fix(rest): X-XSS-Protection Header
* `fa0e2d515` fix(clearingrequest): replace per-call THttpClient with shared ThriftClients instance
* `709dfaeac` fix(rest) : Compilation error fix from different PRs
* `2b2b0c75c` fix(components): correct clearing state priority in autosetReleaseClearingState
* `61933e7d2` fix(rest): update clearing request after editing in request tab
* `5c11a3834` fix(security): Add @PreAuthorize annotation to AttachmentController
* `bafbd42ac` fix(security): Add @PreAuthorize to ScheduleAdminController
* `f874c08c2` fix(project): add null checks for both project and actual in updateProject to prevent NPE
* `b9a63e0fe` fix(vmcomponents): handle NPE and ClassCastException in getVulIdsPerComponentVmId (#3780)
* `e05569f31` fix(rest): Add null check for getReleaseIdToUsage() ...
* `ffa9aad1f` fix(rest): return 400 for missing required request parameters instead of 500
* `96f1a5963` fix(SvmConnector): handle missing keystore
* `251a50819` fix(backend): close FileInputStream in SvmConnector to prevent resource leak
* `05b632d05` fix(importCDX):do not alter unknown domain VCS and revert old changes
* `0c3a7c29d` fix(rest): Unauthorrrized access to backend configurations.
* `1876d51e3` fix(index): check if vcs exists
* `61fe5227e` fix(view): check release.eccInformation not null
* `d8acc1273` Fix/jwt claim validation (#3753)
* `b33e1be65` Fix CORS filter activation and allowed methods (#3735)
* `c7534cf0e` fix(rest): Add logic to delete open clearing requests from request tab, when the project has deleted.
* `34d133488` fix(security): replace newInstance() with newDefaultInstance()
* `738366d2d` fix(security): fix XXE vulnerability in XML parsing
* `79ce6f23b` fix: prevent NoSuchElementException when ...
* `1ed5584d4` fix(licenseinfo): check Optional.isPresent() before get() in DocxGenerator
* `3b0c53f2a` fix(CR): header injection vulnerability.
* `de763bb7c` fix: Prevent NullPointerException in Sw360ProjectService
* `8416467ef` fix(rest): users receive email notification to download project reports for project-only/with-linked-releases
* `5b8bca91a` fix(RepositoryUrl): update default value VCS_HOST
* `9720ece9e` fix(config): update VCS_HOSTS to use JSON array format for config consistency
* `d8e8e7502` fix: Exception Swallowing in UserRepository

### Infrastructure
* `912b15d27` refactor(licenses): replace String concatenation with StringBuilder
* `b990ed902` docs(api): add Swagger @ApiResponse status code documentation for additional controllers
* `842d5ee76` chore(docs/swagger): add @ApiResponses annotations for ...
* `ba7d5a24d` chore(docs/swagger): add OpenAPI annotations for ImportExportController, LicenseController and UserController
* `3739ad2f4` chore(core): remove redundant String.format
* `76caf9ae4` chore(docs/swagger): add OpenAPI annotations for ReleaseController
* `414a2f62c` chore(docs/swagger): add OpenAPI annotations for ProjectController
* `aeae97f81` chore(deps): bump org.springframework:spring-webmvc
* `8979d0ec0` chore(deps): bump actions/cache from 5.0.3 to 5.0.4
* `b149d3a08` chore(deps): bump github/codeql-action from 4.32.6 to 4.33.0
* `ebe9dcc80` chore(deps): bump keycloak/keycloak from `a7b0cb7` to `8d44614`
* `e2ab8ca4d` perf(cloudant): use static client with retries
* `805205f3e` perf(gson): reuse Gson objects
* `eec790b27` chore(deps): bump step-security/harden-runner from 2.15.1 to 2.16.0
* `6904e658b` chore(deps): bump https://github.com/gitleaks/gitleaks
* `93cb74714` perf(licenseinfo): remove redundant stream collection in obligation mapping
* `3584fc7f2` chore(deps): bump https://github.com/pre-commit/pre-commit-hooks
* `847926002` chore(deps): bump https://github.com/compilerla/conventional-pre-commit
* `58a065cac` chore(deps): bump actions/dependency-review-action from 4.8.3 to 4.9.0
* `f904ba4f2` chore(deps): bump https://github.com/pylint-dev/pylint
* `5efa1d134` chore(deps): bump docker/setup-qemu-action from 3.7.0 to 4.0.0
* `52c9d90b5` chore(deps): bump https://github.com/gitleaks/gitleaks
* `70ffa370b` chore(deps): bump docker/metadata-action from 5.10.0 to 6.0.0
* `a08389fc8` chore(workflow): update workflow for containers
* `e4ec0c915` chore(config): remove unused config
* `6a35ca228` chore(lint): fix some style linter errors
* `26a083764` docs: update README for CouchDB password setup
* `e13be358d` chore(deps): bump docker/login-action from 3.7.0 to 4.0.0
* `9dd307df6` chore(deps): bump step-security/harden-runner from 2.15.0 to 2.15.1
* `0a8c4bab5` chore(deps): bump docker/setup-buildx-action from 3.12.0 to 4.0.0
* `8cd0f096b` chore(deps): bump docker/build-push-action from 6.19.2 to 7.0.0
* `1fd521312` chore(deps): bump github/codeql-action from 4.32.4 to 4.32.6
* `4df420199` chore(deps): bump com.fasterxml.jackson.core:jackson-core
* `b35f52c48` chore(deps): bump actions/upload-artifact from 6.0.0 to 7.0.0
* `043db8adb` chore(deps): bump step-security/harden-runner from 2.14.2 to 2.15.0
* `4955cc43e` chore(deps): bump actions/dependency-review-action from 4.8.2 to 4.8.3
* `205f8d670` chore(deps): bump github/codeql-action from 4.32.3 to 4.32.4
* `d444ed5bf` ci: cancel stale PR workflow runs using concurrency

## sw360-20.0.0-rc-1
This is a first release candidate for SW360 in the line of next major release
version 20.0.0 of SW360. The candidate includes numerous features, corrections,
and improvements over the previous release
[20.0.0-beta](https://github.com/eclipse-sw360/sw360/releases/tag/sw360-20.0.0-beta)

This release serves as a preview of the upcoming major version 20.0.0 for
testing and should not be used in production environments.

Highlight of the changes includes:
* Various vulnerabilities and security fixes.
* More endpoints created for the support of new UI project.
* Improvements on KeyCloak sync and user management.
* Improved performance, better pagination, better security posture.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Aashish Jha <aashishjha1107@gmail.com>
> Aditya Vishe <adityavishe67@gmail.com>
> afsahsyeda <afsah.syeda@siemens-healthineers.com>
> airajena <airajena0@gmail.com>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Ali <aligadallah14@gmail.com>
> Aman_Cool <aman017102007@gmail.com>
> amritkv <er.akverma8@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> drockparashar <pranshu007parashar@gmail.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> Helio Chissini de Castro <dev@heliocastro.info>
> Hritik Raj <hritik23154049@akgec.ac.in>
> Keerthi B L <keerthi.bl@siemens.com>
> Md Ali <mdali620563@gmail.com>
> naitikk31 <DARJINAITIK7@GMAIL.COM>
> Nikesh kumar <kumar.nikesh@siemens.com>
> RITANKAR SAHA <ritankar.saha786@gmail.com>
> Rohit11544 <brohit11544@gmail.com>
> Rudra Chopra <prabhuchopra@gmail.com>
> saiteja-in <vurukondasaiteja13@gmail.com>
> Sameed <sameed.ahmad@siemens-healthineers.com>
> Sandip Mandal <sandipsmmandal02@gmail.com>
> Sathwik Hejamady Bhat <sathwikhbhat@gmail.com>
> Shivamrut <gshivamrut@gmail.com>
> Suhas2109 <suhas.n@siemens-healthineers.com>
> Taanvi Khevaria <149520227+taanvi2205@users.noreply.github.com>
> tanwar-div <tanwarkheritalwana@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `917b70103` feat(rest): add configurable API token length property
* `638345288` feat(ai): add initial AI safeguards for backend
* `026265668` feat(search): double quotes search functionality.
* `2e7db457f` feat(rest): Optimize addLicenseToLinkedReleases() with parallel execution
* `ff859fe0b` feat(resourceserver): Add endpoint to fetch linked packages for a release
* `db5ee473d` feat(kc): update KC UserGroup if exists in CouchDB
* `f935901b8` feat(attachmentUsage): Store Ignore Licenses for Generating License Info in Attachment Usage
* `5916e035a` feat(attachmentUsage): Store Ignore Licenses for Generating License Info in Attachment Usage
* `321bcb493` feat(attachmentUsage): Store Ignore Licenses for Generating License Info in Attachment Usage
* `42e6dff0f` feat(version): Add /version endpoint to use by frontend and API only applications
* `d18521ac8` feat(swagger): Add s runtime switch for swagger authentication
* `4d12ca7b7` feat(Request): Show open MR to the creator
* `3dd17445f` feat(REST): Add includeSubproject parameter to licenseInfo
* `f4a0adbf8` feat(KeyCloak): Use UserRepository
* `f8cefd7e8` feat(rest) : Endpoint to fetch UsageInfo for release merge
* `8094c5a9e` feat(CR): Add pagination and filtering to clearing requests endpoint
* `9b43ebfa7` feat(backend): enhance error logging in ComponentDatabaseHandler.getComponent
* `c74ee8d80` feat(OSADL): use Spring flex for reactive import
* `7dad3fdba` feat(obligations): get texts as separate nodes
* `ce1c38c47` feat(Vulnerability): Added svm link for external id
* `f13ea427f` feat(CycloneDX): Added null check for export SBOM
* `54c453f83` feat(rest): enhance licenses API with missing fields and quick filter
* `029f741ad` feat(projects): endpoint to read projects
* `d48cef8c4` feat(vulnerabilities): search on title or CVE
* `3bc125355` feat(rest): add ISR attachment support to licenseFileList endpoint
* `34df8a27d` feat(rest): add attachmentId query param to licenseFileList endpoint
* `aecaf2053` feat(xss): migrate deserialize logic to Jackson
* `d356a4663` feat(search): add sorting index for lucene search
* `b4834c223` feat(rest): api for importing users via a .csv file
* `83dc08ba3` feat(ImportCDX): remove VCS URL redirection logic
* `9d4afa6ab` feat(rest): Api endpoint to retrieve package usage count
* `5eb295ef6` feat(rest): Get license clearing counts based on clearing status
* `47060fe70` feat(docker): Add SW360_IMAGE var to enable custom images
* `722d6d0c7` feat(report) : show release name under acknowledgement in readmeoss file.
* `53a00d797` feat(project): add tags to embedded
* `0ba195593` feat(Obligation) : Fields_missing_in_GET_PATCH_call_to_obligation_at_project_page
* `f4f7c1ff9` feat(Obligation) : Fields_missing_in_GET_PATCH_call_to_obligation_at_project_page
* `9ac3c44ff` feat(Rest): Added comment for package table in LinkedPakages
* `cb4c2017e` feat(importCDX): make CDX importer compatible for non-package comps
* `264e8a004` feat(ci): use couchdb as actions service
* `9c0938aa4` feat(project): Add clearingRequestId to getAllProjects endpoint response
* `c6a244828` feat(fossology): v2 endpoints refactor
* `36a51de30` feat(release): paginate /releases endpoint
* `a631711b0` feat(ClearingRequest): Count all non-OSS components in the CR comments

### Corrections
* `d1c7b7adb` fix(attachment): handle url-encoded filenames
* `aa0e3e2dc` fix(component): file path traversal vulnerability.
* `8f70ebd3c` fix(rest): add ADMIN authorization to sensitive API endpoints
* `f3acb380d` fix(rest): Prevent NullPointerException in VulnerabilityController.getSortedList
* `b408799ce` fix(rest): close streams in license upload/download
* `f6510d7e3` fix(CDXImporter): Do not remove valid URL string after .git
* `9c35d0504` fix(rest): correct OSADL license obligations error message
* `b5ef67b8b` fix(security): Add missing @PreAuthorize annotation on OSADL import endpoint
* `cd2dc45f4` fix(version): fix version comment
* `5d45a48f5` fix(rest): Correct Swagger UI API request URL path
* `be75a83e2` fix(Moderation): Prevent empty moderation requests when no release changes detected
* `7079b715c` fix(rest): prevent silent data loss in obligation update
* `06c98bb2a` fix(Project): LicenseClearing count to follow camelCasing
* `e9874d9cf` fix(rest) : FilenameChanges for ComponentReport Download from Mail-URL
* `dc6d1cb16` fix(rest): Map vcs field correctly in component update request
* `06d7d6462` fix(controller): fix catch statement
* `21740eda4` fix(rest): prevent null in HAL response for missing licenses
* `e1a5efa8f` fix(attachment): Prioritize attachment filename from request body
* `608a18578` fix: make project mainlineState field required (#3543)
* `f93bfeeb3` fix(docs): fix broken link to Liferay setup
* `20234d333` fix: add batch endpoint for license clearing counts to remove 502 errors
* `0fd5d09d5` fix(KeyCloak): Organization Mapper missing in backend
* `16a36f1cf` fix(Obligation): Fixed update obligation
* `499def947` fix(vendors): fix search and pagination
* `c055617fa` fix(swagger): Use the real backend, not hardcoded localhost
* `db13b73a0` fix(clearingRequest): add missing fields
* `acca246d8` fix(CR): Allow multiple state values in CR state param (#3570)
* `b5484d18a` fix(rest): Add shortname field to license REST API response.
* `a2e247a93` fix(LicenseInfo): null check for license text.
* `bbaf2d9b9` fix(rest): Correct 'obliagtion' typo to 'obligation'
* `a3e595109` fix(backend) : Merged release updation failure in restricted projects.
* `8edaedc10` fix(obligation): fix the pagination /obligations
* `47b184e77` fix(test): fix test cases for OSADL import
* `a1ae300a4` fix(licenses): resolve OSADL import error
* `e13121ee1` fix(obligations): new function getWithTextNodes
* `8eebe39d9` fix(rest): allow external license references in release updates
* `63cf6c684` fix: Disable arm64 docker builds for now
* `fe64dad20` fix(rest) : Project Obligation should have default status "Open"
* `8c0dc42d0` fix(licenses): create new search function
* `17ec8de50` fix(projects): handle empty project searches
* `168b6dd4c` fix(docs): fix doc for /network/{id}/ endpoints
* `738123fca` fix(rest): sync CSV import with old code
* `3fff93d20` fix(component): accept comment in requestBody
* `482d3a056` fix(component): allow mr comment with delete
* `19337ae09` fix(release): allow mr comment with delete
* `5b52d84c3` fix(project): add validation for empty keys in project fields
* `888f3e71d` fix(api): send both read and write properties
* `8ce3bbcfe` fix(config): fix disable of API write token
* `d4c268d3b` fix(attachments): prevent deletion of attachments shared by multiple releases
* `30a17542e` fix(REST):null error in license info
* `2b9385c71` fix(docker): Use the correct Thrift binary
* `923df8c45` fix(Dockerfile): fix version of maven
* `c7396754f` fix(docker): Remove apt cache
* `38f7c551d` fix(docker): use new ubuntu-nobel for thrift
* `95eaf2f15` fix(docker): fix version to mentioned tags
* `6a43cf79b` fix(utils): check CR date >=
* `dae41fabe` fix(script): Adding missing documentation for 062_update_packagids_to_map-py
* `ffbd54567` fix(keycloak): use version property for maven
* `b42052ae2` fix(Release): listing the source files names for the license in release.
* `900da12e0` fix(jackson): split versions for annotation
* `05ae5908d` fix(REST): 500 internal server error on deleting a pkg linked to a release
* `82c192a76` fix(script): Modified script to include limit for fetching the query result
* `688ca8591` fix(CDXImport): Trim VCS URLs before processing
* `196fbbaeb` fix(vulnerability): default sort with lastUpdated
* `7b905c972` fix(sbom-import): handle invalid VCS URLs in SBOM-import
* `6f9d65572` fix(test): fix test for LicenseTest
* `e24572f42` fix(project-controller): Prevent NPE when generating license info
* `0e35e4a98` fix(spdx): fixed the spdx import error
* `99a92ed5d` fix(vulnerability): use actual field name for sort
* `fd6b6f4f4` fix(user): use actual field name for sort
* `182542e88` fix(project): use actual field name for sort
* `d6987d24b` fix(component): use actual field name for sort
* `8c80caa5a` fix(fossology): fix exception handling
* `502c90062` fix(rest) : Avoid multiple entries of same license in ReadMeOSS generated from SW360 for html download
* `1ec23291f` fix(rest) : Check vendor usage before delete
* `1054d7ef6` fix(sbom): add support for older CycloneDX XML/JSON format
* `2c05801a6` fix(mockito): add mockito as javaagent
* `28ce1de34` fix(spring-security): replace deprecated method
* `fbe0c2710` fix(spring): deprecated MockBean with MockitoBean

### Infrastructure
* `ee0f71a0a` chore(deps): bump github/codeql-action from 4.32.2 to 4.32.3
* `b384406d7` chore(deps): bump docker/build-push-action from 6.18.0 to 6.19.2
* `d816a53ef` docs: correct install-thrift.sh path in README
* `e003dba55` refactor(rest): migrate RequestMapping(method=...) to composed mapping annotations
* `90238bfc1` docs: clarify build requirements for partial builds
* `147c14a18` chore(deps): bump github/codeql-action from 4.32.0 to 4.32.2
* `cb5c78484` chore(deps): bump step-security/harden-runner from 2.14.1 to 2.14.2
* `c774d19c1` chore(deps): bump step-security/harden-runner from 2.14.0 to 2.14.1
* `4120ded19` chore(deps): bump github/codeql-action from 4.31.11 to 4.32.0
* `af43be260` chore(deps): bump docker/login-action from 3.6.0 to 3.7.0
* `1f09c6db2` chore(deps): bump actions/cache from 5.0.2 to 5.0.3
* `ba9cb335e` chore(deps): bump org.apache.commons:commons-text from 1.14.0 to 1.15.0
* `588a377c2` chore(deps): bump org.assertj:assertj-core from 3.27.5 to 3.27.7
* `a667b7367` chore(deps): bump actions/checkout from 6.0.1 to 6.0.2
* `a5c8a17ee` chore(deps): bump actions/setup-java from 5.1.0 to 5.2.0
* `025c5af93` chore(deps): bump github/codeql-action from 4.31.10 to 4.31.11
* `f27f58f59` chore(deps): bump webiny/action-conventional-commits from 1.3.0 to 1.3.1
* `208ea1bc2` chore(deps): bump keycloak.version from 26.4.1 to 26.5.2
* `5d4c157f6` chore(keycloak): add the terraform scripts for KC
* `8680fc330` refactor(kc): consolidate constants
* `9ce9022cf` chore(kc): rearrange code
* `72d56c93b` refactor(rest): Replace logging anti-patterns with proper Log4j2 logging
* `05a8f84a8` docs: fix grammar in README
* `f9d8f2b70` chore(deps): update jackson-annotations-2.21
* `d9e8e3ef9` chore(deps): bump jackson.version from 2.20.1 to 2.21.0
* `7aece9120` chore(deps): bump github/codeql-action from 4.31.9 to 4.31.10
* `ff7a1f88a` chore(deps): bump actions/cache from 5.0.1 to 5.0.2
* `2f33c6945` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `2f84d7b00` chore(swagger): Allow get /version endpoint unathenticated
* `d7b285fd1` chore(deps): bump com.jayway.jsonpath:json-path from 2.9.0 to 2.10.0
* `b5361804c` chore(license): Add final modifier to CONTENT_TYPE constant
* `55b782344` chore(rest): Remove outdated TODO comment from Sw360AuthenticationProvider
* `987b43549` docs(rest): Add OpenAPI examples for MAP value parameters
* `65be75a82` chore(deps): bump org.mockito:mockito-core from 5.20.0 to 5.21.0
* `30daf13b2` chore(deps): bump org.glassfish.jaxb:jaxb-runtime from 4.0.5 to 4.0.6
* `c4603ae62` chore(importer): Remove obsolete commented-out code in ComponentCSVRecord
* `1e247af77` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `88f2ca3b8` chore(deps): bump org.spdx:java-spdx-library from 2.0.1 to 2.0.2
* `caf70e508` chore(deps): revert authorization server to 1.5.5
* `cdcec8560` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `635f5d208` chore(deps): bump actions/cache from 4.3.0 to 5.0.1
* `27f9adeb0` chore(deps): bump docker/setup-buildx-action from 3.11.1 to 3.12.0
* `745268653` chore(deps): bump github/codeql-action from 4.31.7 to 4.31.9
* `cc2d4dff1` chore(deps): bump step-security/harden-runner from 2.13.3 to 2.14.0
* `a2e68ff75` chore(deps): bump actions/upload-artifact from 5.0.0 to 6.0.0
* `5264f7b21` chore(deps): bump org.ow2.asm.version from 9.9 to 9.9.1
* `d0fbb28f8` chore(deps): bump commons-codec:commons-codec from 1.19.0 to 1.20.0
* `52c85f0b4` chore(deps): bump org.apache.logging.log4j:log4j-core
* `b1e780fe8` chore(deps): bump github/codeql-action from 4.31.4 to 4.31.7
* `63d71be5c` chore(deps): bump actions/checkout from 6.0.0 to 6.0.1
* `9ef3d065f` chore(deps): bump step-security/harden-runner from 2.13.2 to 2.13.3
* `60161fcb4` chore(deps): bump actions/setup-java from 5.0.0 to 5.1.0
* `7dcc43477` chore(deps): bump docker/metadata-action from 5.9.0 to 5.10.0
* `076ea9f15` chore(deps): bump org.apache.maven.plugins:maven-jar-plugin
* `f246d2a62` chore(deps): bump com.ibm.cloud:cloudant from 0.10.9 to 0.10.12
* `d890b6ee2` chore(deps): bump actions/dependency-review-action from 4.8.1 to 4.8.2
* `5f21f2f97` chore(deps): bump actions/checkout from 5.0.0 to 6.0.0
* `7485efab6` chore(deps): bump github/codeql-action from 4.31.2 to 4.31.4
* `2f946e1a8` chore(deps): bump org.apache.maven.plugins:maven-scm-plugin
* `3dfa84275` chore(deps): bump poi.version from 5.4.1 to 5.5.0
* `ede4ffe11` chore(deps): bump org.apache.commons:commons-lang3 from 3.19.0 to 3.20.0
* `29f4c1c89` chore(search): refactor code
* `080db8af9` test(xss): XSS test for project and config body
* `ac67546e9` chore(deps): bump org.cyclonedx:cyclonedx-core-java
* `ba5bc9aa5` chore(deps): bump docker/setup-qemu-action from 3.6.0 to 3.7.0
* `f6153cfdd` chore(deps): bump docker/metadata-action from 5.8.0 to 5.9.0
* `ec902a6bd` chore(deps): bump step-security/harden-runner from 2.13.1 to 2.13.2
* `7c82d7b9a` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.17.7 to 1.17.8
* `3c4c7bec9` chore(deps): bump jackson.version from 2.20.0 to 2.20.1
* `03f664811` chore(deps): bump spring-security.version from 6.5.4 to 6.5.6
* `3fd84198c` chore(deps): bump org.mockito:mockito-core from 5.19.0 to 5.20.0
* `acbc84553` chore(deps): bump github/codeql-action from 4.31.0 to 4.31.2
* `61179b2a3` chore(deps): bump org.apache.maven.plugins:maven-enforcer-plugin
* `97f9c1b97` chore(deps): bump org.jetbrains:annotations from 26.0.2 to 26.0.2-1
* `037502291` chore(deps): bump org.apache.maven.plugins:maven-war-plugin
* `ba8fdda8e` chore(deps): bump springframework.version from 6.2.11 to 6.2.12
* `2b1dcd81c` chore(deps): bump github/codeql-action from 4.30.8 to 4.31.0
* `0fb98335c` chore(deps): bump actions/upload-artifact from 4.6.2 to 5.0.0
* `8568e57dc` chore(deps): bump com.ibm.cloud:cloudant from 0.10.8 to 0.10.9
* `f0a5c5723` chore(deps): bump keycloak.version from 26.4.0 to 26.4.1
* `b5cc091d4` chore(deps): bump org.apache.maven.plugins:maven-compiler-plugin
* `991085b43` chore(deps): bump org.spdx:java-spdx-library from 2.0.0 to 2.0.1
* `9073eaa60` chore(deps): bump github/codeql-action from 3.30.6 to 4.30.8
* `30a385223` chore(deps): bump actions/dependency-review-action from 4.8.0 to 4.8.1
* `42455f180` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `55ff13fc2` chore(deps): bump log4j2.version from 2.25.1 to 2.25.2
* `f6706b0cd` chore(deps): bump keycloak.version from 26.3.4 to 26.4.0
* `2650b482f` chore(deps): bump org.ow2.asm.version from 9.8 to 9.9
* `e035f05af` docs(readme): update versions — Java 11→21, Thrift 0.16→0.20
* `3f78b60be` docs(project): update doc for saveAttachmentUsages
* `03a0b09cc` chore(deps): bump org.apache.commons:commons-lang3 from 3.18.0 to 3.19.0
* `d2d456cd1` chore(deps): bump maven and tomcat
* `80d9346f6` docs: Link to Homepage in Readme.md
* `89a4ac168` chore(deps): bump github/codeql-action from 3.30.5 to 3.30.6
* `dce515d03` chore(deps): bump ossf/scorecard-action from 2.4.2 to 2.4.3
* `eba833f97` chore(deps): bump docker/login-action from 3.5.0 to 3.6.0
* `364c73be3` chore(deps): bump org.cyclonedx:cyclonedx-core-java
* `691193f8f` chore(deps): bump org.apache.maven.plugins:maven-dependency-plugin
* `c70f2193c` chore(deps): bump com.tngtech.jgiven:jgiven-maven-plugin
* `2fa88ff50` chore(deps): bump httpcore5.version from 5.3.5 to 5.3.6
* `49386ab84` chore(deps): bump tomcat from `0e81ad1` to `2b3894d`
* `c04411ebf` chore(deps): bump actions/dependency-review-action from 4.7.3 to 4.8.0
* `285270de9` chore(deps): bump actions/cache from 4.2.4 to 4.3.0
* `e07ab2850` chore(deps): bump github/codeql-action from 3.30.3 to 3.30.5
* `c5d8b1e03` chore(deps): bump maven from `674ec81` to `42f00a9`
* `a78642404` chore(deps): bump org.codehaus.mojo:versions-maven-plugin
* `04e417557` chore(deps): bump jakarta.xml.bind:jakarta.xml.bind-api
* `58f56fa91` chore(deps): bump com.google.code.gson:gson from 2.13.1 to 2.13.2
* `818b73af3` chore(deps): bump tomcat from `5d1ecfc` to `0e81ad1`
* `7b32c18bb` chore(deps): bump maven from `4983394` to `674ec81`
* `51262a00d` chore(deps): bump org.apache.maven.plugins:maven-javadoc-plugin
* `18496943f` chore(deps): bump org.assertj:assertj-core from 3.27.4 to 3.27.5
* `8a30960d8` chore(deps): bump com.google.guava:guava from 33.4.8-jre to 33.5.0-jre
* `dd6cbe2b4` chore(deps): bump keycloak.version from 26.3.3 to 26.3.4
* `9733c7ff3` chore(deps): bump org.springframework.security:spring-security-core
* `2a74f543f` chore(deps): bump springframework.version from 6.2.10 to 6.2.11
* `0ed53a485` chore(deps): bump github/codeql-action from 3.30.1 to 3.30.3
* `787a5a511` chore(deps): bump step-security/harden-runner from 2.13.0 to 2.13.1
* `c88c7070f` chore(deps): bump maven from `1feb8b0` to `4983394`
* `eea605081` chore(deps): bump tomcat from `e72d685` to `5d1ecfc`
* `009dfec08` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `b4c3467fe` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `ff9501646` chore(deps): bump springdoc-openapi-stater-common.version
* `d7b39ca68` chore(deps): bump jackson.version from 2.19.2 to 2.20
* `4d5e1ba15` chore(deps): bump com.ibm.cloud:cloudant from 0.10.7 to 0.10.8
* `ce453b788` chore(deps): bump com.ibm.cloud:cloudant from 0.10.6 to 0.10.7
* `691eb7520` chore(deps): bump github/codeql-action from 3.29.11 to 3.30.1
* `1f51e267f` chore(deps): bump tomcat from `6df06d4` to `e72d685`
* `14756cbd2` chore(deps): bump maven from `fe1de86` to `1feb8b0`
* `dfbaca8df` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `c3f221fb2` chore(deps): bump httpcore5.version from 5.3.4 to 5.3.5
* `3f9b797d8` chore(deps): bump actions/dependency-review-action from 4.7.2 to 4.7.3
* `3bfd8c33d` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `fcfedbc45` chore(deps): bump springdoc-openapi-stater-common.version
* `8b95ca19f` test(integration): Added DatabaseSanitation tests in DatabaseSanitationTest
* `a5b70d0d8` test(integration): Added ClearingRequest tests in ClearingRequestTest
* `38b7113c6` test(integration): Added ModerationRequest tests in ModerationRequestTest
* `fa7ff49b5` chore(deps): bump keycloak.version from 26.3.2 to 26.3.3
* `f9ba18add` chore(deps): bump github/codeql-action from 3.29.9 to 3.29.11
* `24c6bb699` chore(deps): bump actions/dependency-review-action from 4.7.1 to 4.7.2
* `991a5a3c4` chore(deps): bump actions/setup-java from 4.7.1 to 5.0.0
* `9f220063a` chore(deps): bump spring-security.version from 6.5.2 to 6.5.3
* `279630a34` chore(deps): bump org.mockito:mockito-core from 5.18.0 to 5.19.0
* `ceed3661f` chore(deps): bump actions/checkout from 4.2.2 to 5.0.0
* `8eb6d2562` chore(deps): bump github/codeql-action from 3.29.8 to 3.29.9
* `41e2e495c` chore(deps): bump maven from `1829262` to `fe1de86`
* `0f5ee9371` chore(deps): bump tomcat from `a879b8c` to `6df06d4`
* `b2fab679a` chore(deps): bump org.apache.maven.plugins:maven-javadoc-plugin
* `4fabbde18` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.17.6 to 1.17.7
* `eed1c127b` chore(deps): bump springframework.version from 6.2.9 to 6.2.10
* `587678bd2` test(integration): Added Department tests in DepartmentTest
* `4aac59d1f` test(integration): Added ChangeLog tests in ChangeLogTest
* `2454ace69` test(integration): Added ChangeLog tests in ChangeLogTest
* `22d5dfc24` chore(deps): bump commons-cli:commons-cli from 1.9.0 to 1.10.0
* `0221a7ebb` chore(deps): bump net.minidev:json-smart from 2.5.2 to 2.6.0
* `b02a90740` chore(deps): bump org.apache.commons:commons-csv from 1.14.0 to 1.14.1
* `d9508525d` chore(deps): bump com.ibm.cloud:cloudant from 0.10.4 to 0.10.6
* `ea8853493` chore(deps): bump org.assertj:assertj-core from 3.27.3 to 3.27.4
* `476314ba1` chore(deps): bump github/codeql-action from 3.29.7 to 3.29.8
* `ec8ca3227` chore(deps): bump actions/cache from 4.2.3 to 4.2.4
* `ae7736639` chore(deps): bump jakarta.mail:jakarta.mail-api from 2.0.1 to 2.0.2
* `8bbf257df` chore(deps): bump docker/login-action from 3.4.0 to 3.5.0
* `f6f332aff` chore(deps): bump tomcat from `52a7c26` to `a879b8c`
* `027f72d47` chore(deps): bump maven from `fb525d5` to `1829262`
* `f08fbe9a4` chore(deps): bump com.sun.mail:jakarta.mail from 2.0.1 to 2.0.2
* `558851af1` perf(project): improve indexing situation
* `21c220769` test(integration): Added Obligation tests in ObligationTest
* `38b38b55e` chore(deps): bump docker/metadata-action from 5.7.0 to 5.8.0
* `4fdcbb1b1` chore(deps): bump github/codeql-action from 3.29.4 to 3.29.5
* `d09cd0297` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `c2a33124b` chore(deps): bump org.apache.commons:commons-compress
* `f6c54f1ae` chore(deps): bump org.apache.commons:commons-text from 1.13.1 to 1.14.0
* `e7863401c` test(integration): Added Package tests in PackageTest
* `8805a7e06` test(integration): Added License integration tests in LicenseTest
* `fc27fb586` test(integration): Added Schedule integration tests in ScheduleTest
* `318982c98` test(integration): Added Vulnerability integration tests in VulnerabilityTest
* `d96e40487` test(integration): Added Configuration integration tests in ConfigurationsTest
* `d9534fd8b` test(integration): Added Vendor integration tests in VendorTest
* `883f6c27b` test(integration): added additional importExport integration tests in ImportExportTest
* `e0d14130c` test(integration): added importExport integration tests in ImportExportTest
* `4d3cc9b2b` chore(deps): bump commons-io:commons-io from 2.19.0 to 2.20.0
* `4fd4d376d` chore(deps): bump commons-codec:commons-codec from 1.18.0 to 1.19.0
* `557db2018` chore(deps): bump spring-security.version from 6.5.1 to 6.5.2
* `ce612cd3c` chore(deps): bump keycloak.version from 26.3.1 to 26.3.2
* `fd154c8ba` chore(deps): bump github/codeql-action from 3.29.2 to 3.29.4
* `8b0e1c9c9` test(integration): added Health integration tests in HealthTest
* `0e9d91f0a` test(integration): added attachment integration tests in AttachementTest
* `418990544` test(integration): added project integration tests in ProjectTest
* `928d8ae6f` chore(utils): fix exception logging in readConfig
* `1b75cd44f` chore(deps): bump step-security/harden-runner from 2.12.2 to 2.13.0
* `fc8619f0d` chore(deps): bump maven from `615bd38` to `fb525d5`
* `34a3e0d76` chore(deps): bump tomcat from `5cfc710` to `52a7c26`
* `a897dcf8e` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `bf022a969` chore(deps): bump org.apache.maven.plugins:maven-enforcer-plugin
* `17ec2348a` chore(deps): bump jackson.version from 2.19.1 to 2.19.2
* `4bc606174` chore(deps): bump springframework.version from 6.2.8 to 6.2.9
* `7bb894cce` test(integration): added release integration tests in ReleaseTest
* `f8c8df2cb` chore(datahandler): migrate deprecated APIs
* `ea7925a57` test(integration): added component integration tests in ComponentTest (#3263)
* `ab0f05952` test(integration): added user integration tests in UserTest
* `acc4e2a04` chore(test): upgrade JUnit test cases
* `5125fb4e0` docs(licenseinfo): better excp for wrong generator
* `e164ab4cf` chore(deps): bump org.apache.maven.plugins:maven-enforcer-plugin
* `0be793f84` chore(deps): bump tomcat from `5ea8fbd` to `5cfc710`
* `23e3f82c4` chore(deps): bump keycloak.version from 26.3.0 to 26.3.1
* `8ba215768` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `b657b19b7` chore(deps): bump log4j2.version from 2.25.0 to 2.25.1
* `9ac53148f` chore(deps): bump org.apache.commons:commons-lang3 from 3.17.0 to 3.18.0
* `0ddfe73d6` test(restdocs): add unit test for downloadUsers endpoint in ImportExportSpecTest

## sw360-20.0.0-beta
This is a beta release for the next major version 20.0.0 of SW360. The release
includes numerous features, corrections, and improvements over the previous
release 19.2.0.

This release serves as a preview of the upcoming major version 20.0.0 for
testing and should not be used in production environments.

Highlight of the changes includes:
* Various vulnerabilities and security fixes.
* More endpoints created for the support of new UI project.
* Improvements on KeyCloak sync and user management.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Achal Jhawar <35405812+achaljhawar@users.noreply.github.com>
> bibhuti230185 <bibhuti230185@gmail.com>
> Bibhuti Bhusan Dash <bibhuti230185@gmail.com>
> deo002 <oberoidearsh@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> harshitg927 <121371860+harshitg927@users.noreply.github.com>
> Himanshu A Garode <himanshu2006garode@gmail.com>
> Kaushlendra Pratap <kaushlendra-pratap.singh@siemens.com>
> Keerthi B L <keerthi.bl@siemens.com>
> Mohamed Hanafy <mohamed.hanfy.dev@outlook.com>
> Nikesh kumar <kumar.nikesh@siemens.com>
> nikesh <kumar.nikesh@siemens.com>
> pranayh24 <pranayheda24@gmail.com>
> Rajnish Kumar <22it3036@rgipt.ac.in>
> Rudra Chopra <prabhuchopra@gmail.com>
> Sameed Ahmad <141239852+sameed20@users.noreply.github.com>
> sathwik-y <sathwik.yellapragada@gmail.com>
> suvrat1629 <suvrat1629@gmail.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `080b277bb` feat(importCDX): enhance importer VCS sanitization
* `c87d2c6b2` feat(vuln): pagination on vulnerabilities endpoint
* `d588c924d` feat(project): use DB side pagination
* `46cc985bd` feat(component): use DB side pagination
* `13a9c716a` feat(datahandler): prepare for paginated queries
* `0ba6dd02e` feat(docs): add other response types in docs
* `e4103eb3e` feat(keycloak): set externalId on sync
* `85986c781` feat(Keycloak): Enhance user synchronization with batch processing and retry logic
* `e01a4e9f6` feat(core): introduce quick search functionality for vulnerabilities
* `59f5c49fd` feat(config): add old UI configs
* `44e6f563f` feat(config): move more configs to DB
* `64158b1bd` feat(rest): new Security user role.
* `7be4e0675` feat(Release): Need createdBy field for list of releases under a component
* `b25398586` feat(Release) : Automate_check_for_Source_Code_Download_URL_1650
* `178743477` feat(rest): endpoint to get fossology connection configuration data.
* `310434d5e` feat(obligation): add field comparators
* `a75e59bbb` feat(rest) : QuickFilter for Obligation page
* `bcf5141a7` feat(rest) : Completed code for advance-search for packages
* `3b929a059` feat(Rest): Advance search for packages
* `3ca1d5b6e` feat(rest): add SBOM file validation for SPDX and CycloneDX formats
* `bbb4c6c01` feat(rest): endpoint to get src file list for the licences.
* `24d9d7df8` feat(keycloak): allow thrift loc to be configured
* `1480c0c75` feat(rest): add additional fields to clearing request endpoint.
* `c4b541310` feat(rest): getting license info from release attachment's content id.
* `d1a51acfa` feat(rest): download users endpoint in CSV format
* `b9be6bace` feat(test): add test for invalid /mergeComponent
* `93928eeab` feat(component): validate merge selection
* `2086cf14d` feat(Rest): adding filter search in license clearing get endpoint.
* `d7a6e4d28` feat(ECC): Add field containsCryptography in Release ECC-Backend
* `35aa150eb` feat(rest): fossology attachment configs to API
* `85e406126` feat(rest): added AttachmentCleanUpControllerTest
* `eae223d9a` feat(rest): added search API integration tests
* `f5493594f` feat(rest): added tests for ecc rest endpoints

### Corrections
* `d07f0d922` fix(rest): add documentation for license types usage in admin view.
* `37c9a5951` fix(resource): no config read at init
* `1e63f38dc` fix(test): disable ssl health endpoint not used
* `999eccda1` fix(xss): test for null value for strip
* `c75442858` fix(spring): upgrade to 3.5.3 from 3.3.3
* `82e16b696` fix(rest): add license type usage check and restructure delete API response
* `8fe11c797` fix(rest): add vendor existence validation in getReleases endpoint
* `18ac76e0c` fix(rest): handle missing component ID with 404 response.
* `176a70f56` fix(release): throw appropriate exceptions
* `de970cafd` fix(rest): add endpoint to  merge two releases.
* `34ff1494e` fix(controller): fix access for SECURITY_USER
* `7722ae9b0` fix(component): skip should accept URLs
* `3831b8a06` fix(Rest): Only admin users can delete license types in the admin license tab.
* `a6dec7574` fix(svm): SVMSyncHandler dont return loop
* `547611a75` fix(rest): fix permission check
* `48893d23a` Fix(Rest): Add quick search for license type.
* `f1ec624ad` fix(bug): Fixed pagination at projects table (#3069)
* `6f6eb2021` Add proper self-link with project ID in licenseClearing endpoint (#3135)
* `7a2680b80` fix(rest) : Missing request param for downloadlicenseinfo report
* `5432c35cd` fix(components): read id for ComponentDTO
* `aa2ca47ef` fix(component): ComponentDTO for /splitcomponent
* `a249b7ef1` fix(component): read list of attachments for merge
* `ab5c62292` fix(rest): improve error messages for invalid SBOM file imports
* `4e26b0553` fix(cloudant): upgrade to 0.10.3 to fix gson issue
* `f55dd3b5f` fix(components): allow field createdBy
* `43c5d1de9` fix(deps): add com.sun.mail:jakarta.mail:2.0.1
* `348337a8f` fix(spdx): fix deps for spdx-library v2
* `c8a756b10` fix(sw360UserGroup): add missing CLEARING_EXPERT
* `cdc2b5dcd` fix(Security) : KeyCloak integration #3087
* `f0f6ac7d6` fix(backend): fix FossologyConfig
* `2bfa0ae41` fix(fossology): fetch download timeout from ConfigContainer repository
* `68236f17d` fix(docs): update scripts/utilities/README.md Documentation (#3066)
* `586bdc3bb` fix(project): return updated releases
* `bdf7648f8` fix(docs): fix OpenAPI docs /fossology/saveConfig

### Infrastructure
* `cce5b2cf9` chore(release): 20.0.0 beta release
* `4461e9ee1` chore(deps): bump org.dom4j:dom4j from 2.1.4 to 2.2.0
* `0f9a61592` chore(deps): bump step-security/harden-runner from 2.12.1 to 2.12.2
* `d52f78f2c` chore(deps): bump github/codeql-action from 3.29.1 to 3.29.2
* `2f76f4fc9` chore(deps): bump org.apache.maven.plugins:maven-gpg-plugin
* `3ddcf3e74` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `d1a9ce73a` chore(deps): bump keycloak.version from 26.2.5 to 26.3.0
* `852f097f8` chore(deps): bump tomcat from `d2f9bdc` to `5ea8fbd`
* `49d03be83` chore(deps): bump maven from `d9f3089` to `615bd38`
* `8bd566560` perf(vuln): use views instead of mango query
* `7ca79f030` chore(rest): paginate users endpoint on DB
* `4ee6294b9` docs(controller): responses for /licensetype/usage
* `e72f8207a` chore(deps): bump maven from `3a4ab32` to `d9f3089`
* `1724114c4` chore(deps): bump github/codeql-action from 3.29.0 to 3.29.1
* `94d5ee4fd` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `dd8fe8dec` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `b7fc0e8a5` chore(deps): bump log4j2.version from 2.24.3 to 2.25.0
* `3d4f3d68b` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.17.5 to 1.17.6
* `384f0c4d7` chore(deps): bump spring-security.version from 6.5.0 to 6.5.1
* `df8addc43` chore(deps): bump docker/setup-buildx-action from 3.10.0 to 3.11.1
* `ea9e7ab95` chore(deps): bump tomcat from `f55695f` to `d2f9bdc`
* `64ef2aacf` chore(deps): bump org.wiremock:wiremock from 3.13.0 to 3.13.1
* `dccbe71fd` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `930c7b33d` chore(deps): bump springdoc-openapi-stater-common.version
* `ee35897ba` chore(deps): bump jackson.version from 2.19.0 to 2.19.1
* `76464f7ba` chore(deps): bump github/codeql-action from 3.28.19 to 3.29.0
* `388c0b024` chore(deps): bump step-security/harden-runner from 2.12.0 to 2.12.1
* `d4814d4dd` chore(deps): bump org.springframework:spring-web from 6.2.7 to 6.2.8
* `72787f9c2` chore(deps): bump org.codehaus.mojo:build-helper-maven-plugin
* `849b1bbca` chore(deps): bump com.ibm.cloud:cloudant from 0.10.3 to 0.10.4
* `0bd9c6bd3` chore(deps): bump github/codeql-action from 3.28.18 to 3.28.19
* `98be9010b` chore(deps): bump maven from `933900d` to `3a4ab32`
* `5bb6a9c5c` chore(deps): bump tomcat from `8058582` to `f55695f`
* `09ababc26` chore(deps): bump ossf/scorecard-action from 2.4.1 to 2.4.2
* `d6f94b768` chore(deps): bump docker/build-push-action from 6.17.0 to 6.18.0
* `39d02c7ac` chore(deps): bump keycloak.version from 26.2.4 to 26.2.5
* `2f537d19a` chore(deps): bump io.github.git-commit-id:git-commit-id-maven-plugin
* `24f1e19f8` chore(deps): bump org.mockito:mockito-core from 5.17.0 to 5.18.0
* `6c06523db` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `c2bfc63c2` chore(deps): bump spring-security.version from 6.4.5 to 6.5.0
* `9b3c09f76` chore(mail): update MR email to include docname
* `5dd802ff4` chore(mail): added more information to the mails
* `57f5de1a2` chore(deps): bump actions/dependency-review-action from 4.7.0 to 4.7.1
* `cfcc346f6` chore(deps): bump docker/build-push-action from 6.16.0 to 6.17.0
* `c7bc2e410` chore(deps): bump github/codeql-action from 3.28.17 to 3.28.18
* `4719c400a` chore(deps): bump tomcat from `7edbb52` to `8058582`
* `e51667a87` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `61e34e9b6` chore(deps): bump org.json:json from 20250107 to 20250517
* `67e95b77a` chore(deps): bump springframework.version from 6.2.6 to 6.2.7
* `c9252e8b1` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `ce650279f` chore(deps): bump maven from `2e3824a` to `933900d`
* `facca5607` chore(deps): bump tomcat from `74925aa` to `7edbb52`
* `b670b4958` chore(deps): bump actions/dependency-review-action from 4.6.0 to 4.7.0
* `aaf3821a4` chore(deps): bump org.apache.commons:commons-text from 1.13.0 to 1.13.1
* `20596228d` chore(deps): bump org.apache.commons:commons-csv from 1.13.0 to 1.14.0
* `2ca22b9c0` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `7eccc398e` chore(deps): bump keycloak.version from 26.2.2 to 26.2.4
* `5f54415ad` chore(deps): bump springdoc-openapi-stater-common.version
* `5bb711b65` chore(deps): bump com.google.code.gson:gson from 2.12.1 to 2.13.1
* `5fcadd5f0` chore(deps): bump github/codeql-action from 3.28.16 to 3.28.17
* `2e88f3a74` chore(deps): bump commons-io:commons-io from 2.18.0 to 2.19.0
* `bfe0f1a85` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `84dcd3432` chore(deps): bump org.wiremock:wiremock from 3.12.1 to 3.13.0
* `d19d4aa71` chore(deps): bump keycloak.version from 26.2.1 to 26.2.2
* `114126423` chore(deps): update to spdx-tools:2.0.1
* `6cc01fa3e` chore(deps): bump org.spdx:java-spdx-library from 1.1.1 to 2.0.0
* `b67e732d6` chore(deps): bump maven from `887820a` to `2e3824a`
* `6fc499912` chore(deps): bump tomcat from `0c14861` to `74925aa`
* `81c6940e4` chore(deps): bump spring-security.version from 6.4.4 to 6.4.5
* `c0c32f235` chore(deps): bump org.apache.commons:commons-collections4
* `eec18988a` chore(deps): bump jackson.version from 2.18.3 to 2.19.0
* `42ee8c79f` chore(deps): bump keycloak.version from 26.2.0 to 26.2.1
* `0423e184c` chore(deps): bump step-security/harden-runner from 2.11.1 to 2.12.0
* `7d505b27e` chore(deps): bump github/codeql-action from 3.28.15 to 3.28.16
* `9dc05434b` chore(deps): bump docker/build-push-action from 6.15.0 to 6.16.0
* `b70e6e036` chore(authorizationserver): remove unused vars
* `5431f4203` chore(deps): bump springframework.version from 6.2.5 to 6.2.6
* `eb02b9a35` chore(deps): bump org.mockito:mockito-core from 5.16.1 to 5.17.0
* `c2684b619` chore(deps): bump com.google.guava:guava from 33.4.0-jre to 33.4.8-jre
* `2964da147` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.15.11 to 1.17.5
* `76cdbacdf` chore(deps): bump tomcat from `1374a56` to `0c14861`
* `a69bf2f49` chore(deps): bump maven from `f1e4a85` to `887820a`
* `bc42ed8cb` chore(deps): bump joda-time:joda-time from 2.13.0 to 2.14.0
* `7e84f9f35` chore(deps): bump org.wiremock:wiremock from 3.12.0 to 3.12.1
* `bc395fbe1` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `f85d5db5f` chore(deps): bump keycloak.version from 26.1.4 to 26.2.0
* `f25a3c9b9` chore(deps): bump commons-codec:commons-codec from 1.17.1 to 1.18.0
* `c1cd81235` chore(deps): bump actions/setup-java from 4.7.0 to 4.7.1
* `85654d998` chore(deps): bump github/codeql-action from 3.28.13 to 3.28.15

## sw360-19.2.0
This minor release includes numerous features, corrections, and improvements
across the SW360 project since the 19.1.0 release.

Highlight of the changes includes:
* Various vulnerabilities and security fixes.
* Unified/simplified REST API error response with Exceptions.
* New endpoint to get and update SW360 config (also making it possible to
  update on fly).
* Multitude of REST API endpoint improvements and additions.
* `linux/amd64` and `linux/arm64` multi-arch docker image support.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Bibhuti Bhusan dash bibhuti230185 <bibhuti230185@gmail.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> duonglq-tsdv <duong1.lequy@toshiba.co.jp>
> Farooq Fateh Aftab <farooq-fateh.aftab@siemens.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> Helio Chissini de Castro <heliocastro@gmail.com>
> hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
> Keerthi B L <keerthi.bl@siemens.com>
> mishraditi <aditimishra91924@gmail.com>
> Mohamed Hanafy <mohamed.hanfy.dev@outlook.com>
> Nikesh kumar <kumar.nikesh@siemens.com>
> Rudra Chopra <prabhuchopra@gmail.com>
> Sameed <sameed.ahmad@siemens-healthineers.com>
> Shi Qiu <shi1.qiu@toshiba.co.jp>
> Shushant <148479955+Shushant-Priyadarshi@users.noreply.github.com>
> Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `2d51a3097` feat(exception): replace deprecated exception
* `f133b896d` feat(Configurations): Add new endpoints that allow to GET/UPDATE SW360 configurations
* `5fa3afec1` feat(version): generate OpenAPI doc version on fly
* `d8f6b01d8` feat(Department): Add new endpoints: - Get/Update department members - Get importing department's log file list and content
* `edec79367` feat(addNewComponentType) : Added new component type COTS-Trusted Supplier
* `e464254be` feat(rest): Added tests for upload and download components
* `d8393a319` feat(rest): Added endpoints to fetch schedule service status
* `a1a01c89d` feat(rest) : Endpoint for export SBOM at project detail page
* `f15fd779a` feat(script): read host, user and pass as args
* `8d5a77ee7` feat(rest): new rest endpoint for edit obligation
* `65db380b9` feat(project): add new values to project state field
* `8c17597a4` feat(exportCDX): update CycloneDX exporter dependency from v1.4 to v1.6
* `a84a42b48` feat(rest): Count of attachments used in different projects.
* `f40e72c3c` feat(rest): create new endpoint for bulk delete function
* `927da5a54` feat(rest) : Search for vendors added.
* `45a53b4e2` feat: Add multiarch for docker image
* `6373bed28` feat(rest) : Comment added to reuse methods for Duplicateobligation functionality
* `e764a5823` feat(rest): endpoint to merge vendor.
* `4bab8d07a` feat(User): Add 2 new endpoints: - Allow Admin user to update user - List all existing department
* `2d0664f2f` feat(rest) : Advanced Search for project page
* `f15ccd798` feat(rest): standardize POST response to include created entity ID
* `c273f1925` feat(rest): create new endpoint to delete ModerationRequests by id.
* `be7606f32` feat(rest): create new enpoint to upload component csv file.
* `068385703` feat(api): complete advance search for components

### Corrections
* `1b92b5135` fix(spdx): add null and empty field checks for SPDX documents
* `2d1ace631` fix(ci): set min version of CMake to 3.5
* `1cb9e8f4e` fix(test): fix test cases for correct exceptions
* `4cba33716` fix(controller): fix further changes after rebase
* `eb73f32c4` fix(Obligations): includes ObligationLevel in get all obligations responses
* `b0d1be0d0` fix(security): remove WebSecurityCustomizer
* `991eb8f0a` fix(xss): ignore essential headers from XSS filter
* `00d3cb129` fix(project): set fields getLicenseObligationData
* `ef153bce9` fix(obligation): fix obligation patch
* `5f6796ee6` fix(rest) : Advancesearch(AdditionalData) for project page with value based search
* `9daf29b74` fix(Project): Resolve issue with embedded type in project release response when length is 0
* `e415d05a4` fix: Set docker main and development image
* `9038d8dd2` fix: Adjust copyrights and licenses properly
* `72dbb8c72` fix(projectService): fix user role check
* `18193631b` fix(rest): Add license information linking for project releases.
* `5336aea47` fix(script): fix addUnsafeDefaultClient.sh script
* `00b552d58` fix(SPDXDocument): Fix bug add SPDX document always return fail
* `d4c0f913c` fix(Token): Fix bug authentication by user token not working
* `5b3535a9b` fix(project): add more null checks for attachments
* `0e9052f23` fix(project): null check at /summaryAdministration
* `840fa9740` fix: Adjust sw360 container build for external thrift
* `e378da720` fix(Admin): fix OAuth Client deserialization and database operations
* `cb52c1ad6` fix(Rest): Create new endpoint to activate the department manually.
* `4adc4a268` fix(rest) : Add licenseInfoHeaderText in summaryAdministration api response
* `cadc213e9` fix(rest) : Moderation update overwrites previous fields
* `d3aeefc6d` fix(Attachment): Make get attachment endpoints of component/release/project consistent - Allow updating project/component/release with attachment data (in a consistent way)
* `48f9159bb` fix(Rest): new endpoint will help to get the package details by projectId.
* `fbea70a91` fix(rest): Added packageIds in project create and update APIs.
* `886ad473c` fix(Rest): Updated the REST endpoint to schedule the upload of release component attachments.
* `975e30f49` fix(importCDX): Add logging for null metadata in sbom.
* `41ea54857` fix(licenseinfo): Corrected the Open Source title in TEXT format to match DOCX format
* `6ba3bf675` fix(rest): Prevent stored XSS
* `5365f10b8` fix(component): add null check for release merge
* `b91d3ad10`  fix(rest): Added code to get obligation releaseView data in project.
* `bbd7a4361` fix(Rest): License overview is not updating in summary page.
* `eeb3c86d4` fix(rest): fix doc for ModerationRequestController
* `663ac8377` fix(rest): Validate comment message while create a moderation request.
* `6dbec3601` fix(rest): adding additional fields to attachmentUsage endpoint.
* `325cf0ef5` fix(deps): Deprecate old commmons-lang library
* `75d3748cc` fix(cloudant): fix structure of elemMatch query
* `aadf18948` fix(report): refactor /reports endpoint
* `20d02c954` fix(doc): fix OpenAPI docs for report controller
* `73726c45e` fix(moderation): fix moderation creation
* `1cd3739bd` fix(rest) : modified attachment info in response to the moderation request rest api
* `1e1c5c1d0` fix(rest): Added code for for updating multiple project attachments.
* `c8b27567f` fix(rest) : Closed Project functionalities not uniform with respect to UI and REST

### Infrastructure
* `57827d8ed` chore(deps): bump org.jacoco:jacoco-maven-plugin from 0.8.12 to 0.8.13
* `9bfa90129` chore(deps): bump com.tngtech.jgiven:jgiven-maven-plugin
* `30d5f61ab` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `40a22ede4` chore(deps): bump poi.version from 5.4.0 to 5.4.1
* `fad1b859a` chore(deps): bump step-security/harden-runner from 2.11.0 to 2.11.1
* `f73f40dc4` chore(deps): bump actions/dependency-review-action from 4.5.0 to 4.6.0
* `9f208baf0` chore(rest): rework exceptions
* `b14bf4058` chore(deps): bump github/codeql-action from 3.28.12 to 3.28.13
* `5387e3fcd` chore(deps): bump maven from `70591cb` to `f1e4a85`
* `87806a5ae` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `5a3acda61` chore(deps): bump springdoc-openapi-stater-common.version
* `b15710833` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `0cded8b31` chore(deps): bump org.ow2.asm.version from 9.7.1 to 9.8
* `d2de95f47` chore(deps): bump httpcore5.version from 5.3.2 to 5.3.4
* `b0e52e4f6` chore(deps): bump org.mockito:mockito-core from 5.15.2 to 5.16.1
* `2a1ea1952` chore(deps-dev): bump com.tngtech.jgiven:jgiven-junit
* `350a8db21` chore(deps): bump com.google.guava:failureaccess from 1.0.2 to 1.0.3
* `b4b475444` chore(deps): bump org.apache.maven.plugins:maven-compiler-plugin
* `197ed98b4` chore(deps): bump springframework.version from 6.2.4 to 6.2.5
* `8c87ab4ed` chore(deps): bump actions/cache from 4.2.2 to 4.2.3
* `403020e2b` chore(deps): bump actions/upload-artifact from 4.6.1 to 4.6.2
* `4809763e4` chore(deps): bump github/codeql-action from 3.28.11 to 3.28.12
* `3ac6ea7df` chore(deps): bump org.springframework.security:spring-security-crypto
* `64a8742a7` doc(sbom): add allowable SBOM export types
* `40c061cdf` chore(controller): fix typo in endpoint name
* `dfe68e180` chore(deps): bump docker/login-action from 3.3.0 to 3.4.0
* `712d613ed` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `1b05c7add` chore(deps): bump com.ibm.cloud:cloudant from 0.10.0 to 0.10.2
* `1ac13a85a` chore(deps): bump keycloak.version from 26.1.3 to 26.1.4
* `dff3a99d9` chore(deps): bump springframework.version from 6.2.3 to 6.2.4
* `fc4910ec0` chore(deps): bump org.cyclonedx:cyclonedx-core-java
* `38e0f199a` chore: Add push docker tag capability
* `4e424695b` refactor(rest): enhance logging and error handling in FossologyRestClient
* `79beaf846` chore(deps): bump docker/build-push-action from 6.13.0 to 6.15.0
* `ac0cf9887` chore(deps): bump docker/metadata-action from 5.6.1 to 5.7.0
* `341fad29b` chore(deps): bump docker/setup-buildx-action from 3.9.0 to 3.10.0
* `c442800bd` chore(deps): bump github/codeql-action from 3.28.10 to 3.28.11
* `1b2c6f8f8` chore(deps): bump tomcat from `0530899` to `1374a56`
* `344b6995f` chore(deps): bump slf4j.version from 2.0.16 to 2.0.17
* `9e584c0a6` chore(deps): bump com.google.code.gson:gson from 2.11.0 to 2.12.1
* `a61d51f79` chore(deps): bump org.assertj:assertj-core from 3.27.2 to 3.27.3
* `be2535da9` chore(deps): bump jackson.version from 2.18.2 to 2.18.3
* `d7869d252` refactor: Fix Thrift to 0.20.0 and split from main docker
* `4ee5a62ff` chore(deps): bump org.apache.velocity:velocity-engine-core
* `5666c6846` chore(deps): bump actions/upload-artifact from 4.6.0 to 4.6.1
* `0e5871fad` chore(deps): bump ossf/scorecard-action from 2.4.0 to 2.4.1
* `30c482edd` chore(deps): bump docker/build-push-action from 6.13.0 to 6.15.0
* `6a431c40c` chore(deps): bump actions/cache from 4.2.0 to 4.2.2
* `d2c4d0bdc` chore(deps): bump keycloak.version from 26.1.1 to 26.1.3
* `188e56fc2` chore(deps): bump github/codeql-action from 3.28.9 to 3.28.10
* `b8c0fd5a9` chore(deps): bump springframework.version from 6.2.2 to 6.2.3
* `01e7f3846` chore(deps): bump spring-security.version from 6.4.2 to 6.4.3
* `3a3f9d902` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `562ab7e42` chore(deps): bump tomcat from `46e15fe` to `0530899`
* `7e0291da8` issue#954
* `31bef0cb6` chore(deps): bump net.minidev:json-smart from 2.5.1 to 2.5.2
* `1b9662cf4` chore(deps): bump tomcat from `c147f0e` to `46e15fe`
* `600b67c3a` chore(deps): bump step-security/harden-runner from 2.10.4 to 2.11.0
* `cdc2f4058` chore(deps): bump org.wiremock:wiremock from 3.10.0 to 3.12.0
* `c9dce5aef` chore(deps): bump ubuntu from `80dd3c3` to `7229784`
* `953221903` chore(deps): bump maven from `a330654` to `70591cb`
* `d38bdd326` chore(deps): bump github/codeql-action from 3.28.8 to 3.28.9
* `975b92433` chore(deps): bump docker/setup-buildx-action from 3.8.0 to 3.9.0
* `b5709ce00` chore(deps): bump org.jetbrains:annotations from 26.0.1 to 26.0.2
* `a64b21d45` chore(deps): bump commons-logging:commons-logging from 1.3.4 to 1.3.5
* `d8b75c575` chore(deps): bump keycloak.version from 26.0.7 to 26.1.1
* `de15ed514` chore(deps): bump poi.version from 5.3.0 to 5.4.0
* `9d2150a9a` chore(deps): bump springdoc-openapi-stater-common.version
* `264ad75cd` chore(deps): bump org.json:json from 20240303 to 20250107
* `72b0dc9dd` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `cb1cc7478` chore(deps): bump actions/setup-java from 4.6.0 to 4.7.0
* `6ed457616` chore(deps): bump github/codeql-action from 3.28.5 to 3.28.8
* `ed92b9b9b` chore(deps): bump maven from `8472bdb` to `a330654`
* `bf6d206d6` chore(deps): bump tomcat from `846c66e` to `c147f0e`
* `c1fbd1bf8` chore(deps): bump com.ibm.cloud:cloudant from 0.9.3 to 0.10.0
* `9c20b870e` chore(deps): bump springframework.version from 6.2.1 to 6.2.2
* `95bd3db56` chore(deps): bump tomcat from `935ff51` to `846c66e`
* `b2dd95270` chore(deps): bump maven from `b89ede2` to `8472bdb`
* `cc1ff1153` chore(deps): bump docker/build-push-action from 6.12.0 to 6.13.0
* `bbf5c570d` chore(deps): bump github/codeql-action from 3.28.1 to 3.28.5
* `9dd4ff409` chore(deps): bump docker/build-push-action from 6.10.0 to 6.12.0
* `dfd4ab2b0` chore(deps): bump step-security/harden-runner from 2.10.2 to 2.10.4
* `226b3f8a1` chore(deps): bump org.apache.commons:commons-csv from 1.12.0 to 1.13.0
* `3658fb2e6` chore(deps): bump httpcore5.version from 5.3.1 to 5.3.2
* `b259a6e55` chore(deps): bump actions/upload-artifact from 4.5.0 to 4.6.0
* `0d4b2abbc` chore(deps): bump github/codeql-action from 3.28.0 to 3.28.1
* `5f002e04c` chore(clients): remove version from clients pom.xml
* `ea7ca60bb` chore(deps): bump org.mockito:mockito-core from 5.14.2 to 5.15.2
* `f07a61e2e` chore(deps): bump org.assertj:assertj-core from 3.27.0 to 3.27.2
* `230334e90` chore(deps): bump org.json:json from 20240303 to 20241224
* `2e4b511b1` chore(deps): bump org.apache.velocity:velocity-engine-core
* `8f65bccab` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `f4fb51b20` chore(deps): bump org.cyclonedx:cyclonedx-core-java from 9.0.5 to 10.1.0
* `dfc187d9f` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.15.10 to 1.15.11
* `fc812cc7c` chore(deps): bump github/codeql-action from 3.27.9 to 3.28.0
* `b4e02713d` chore(deps): bump com.google.guava:guava from 33.3.1-jre to 33.4.0-jre
* `c737350a9` chore(deps): bump org.assertj:assertj-core from 3.26.3 to 3.27.0
* `0043dec55` chore(deps): bump com.squareup.okhttp3:okhttp from 4.10.0 to 4.12.0
* `d35afa4d2` test(components): add test for component filter
* `05472fd45` chore(deps): bump org.jboss.logging:jboss-logging
* `c3d456d49` chore(deps): bump com.tngtech.jgiven:jgiven-maven-plugin
* `ecea61e71` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `ab17c1f93` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `3f5fd9ff7` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `a5d4a5b3f` chore(deps): bump actions/setup-java from 4.5.0 to 4.6.0
* `8e2234e8f` chore: Move dependabot to weekly interval
* `08857345c` chore(deps): bump maven from `85d505f` to `b89ede2`
* `608975d62` chore(deps): bump org.apache.commons:commons-text from 1.12.0 to 1.13.0
* `f59e3b037` chore(deps): bump log4j2.version from 2.24.2 to 2.24.3
* `0e58f511b` chore(deps): bump springframework.version from 6.2.0 to 6.2.1
* `6e09df793` chore(deps): bump spring-security.version from 6.4.1 to 6.4.2
* `5259d8c72` chore(deps): bump docker/setup-buildx-action from 3.7.1 to 3.8.0
* `fcb603df2` chore(deps): bump actions/upload-artifact from 4.4.3 to 4.5.0
* `318da8768` chore(deps): bump org.projectlombok:lombok from 1.18.36 to 1.18.38

## sw360-19.1.0
This minor release includes numerous features, corrections, and improvements
across the SW360 project since the 19.0.0 release.

Highlight of the changes includes:
* Various vulnerabilities and security fixes.
* Multiple new REST API endpoints.
* Improvements on SBOM and CDX import.

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> Afsah Syeda <afsah.syeda@siemens-healthineers.com>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Arun Azhakesan <arun.azhakesan@siemens-healthineers.com>
> dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
> duonglq-tsdv <duong1.lequy@toshiba.co.jp>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> Helio Chissini de Castro <heliocastro@gmail.com>
> hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
> Keerthi B L <keerthi.bl@siemens.com>
> nikesh kumar <kumar.nikesh@siemens.com>
> Rudra Chopra <prabhuchopra@gmail.com>
> Sameed <sameed.ahmad@siemens-healthineers.com>
> Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
> StepSecurity Bot <bot@stepsecurity.io>
> tuannn2 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `2133694fa` feat(rest) : Export Project Create Clearing Request
* `36df4a611` feat(spdx): Add API for feature SPDX Document tab
* `719165516` feat(rest): endpoint to get license info header text.
* `c64470ff8` feat(rest): Add documentation for new clearing size parameter.
* `e02307383` feat(rest) : Rest end point for project ECC Export Spreadsheet
* `9cd8646c1` feat(Component): Add new endpoint that allows user to subscribe and unsubscribe to a component
* `a3edc6cee` feat(Release): Add new endpoint for release subscription
* `8d6315f31` feat(FossologyTrigger): stop repetitive entries of attachment.
* `3a48426c9` feat(ImportCDX):Handle redirection of VCS URLs in SBOM
* `be8d94046` feat(rest): Create new api's in schedule tab.
* `f41b8927d` feat(importCDX): Add functionality to configure release creation when importing SBOM to an existing project
* `ddec17e5d` feat(rest): Add size parameter to clearing request.
* `be032e39c` feat(importCDX): enhance CDX importer to sanitize VCS URLs for non-GitHub domains
* `646c4e1bb` feat(Project): Create new endpoint that allow to duplicate project with network
* `68c1fb737` feat(Release): Add new endpoint to check cyclic links between releases
* `9b32525a3` feat(Project): Add new endpoint that allow to compare project network with default network
* `108ba6700` feat(Project): Add new endpoint to fetch linked releases of linked projects
* `067f9135b` feat(Release): Add new endpoint that allow to get linked releases of release
* `466a8c6d7` feat(Project): Create new endpoint that allow to get linked releases in dependency network of a project
* `75e3bc899` feat(rest): Add endpoint to handle updation of clearing requests.
* `7bcedef6a` feat(rest): endpoint to remove orphaned obligations from project.
* `fa17c2fed` feat(rest): delete a vendor by id.
* `453eff793` feat: Add default user/pwd to couchdb connection
* `e81031333` feat: Add default admin user if database is empty
* `f98db4ff4` feat(rest): Add pagination to get clearing requests endpoint and fix 403 forbidden error
* `33012fdc2` feat(REST):fetch releases that are in NEW_CLEARING state and have a SRC/SRS attachment using parameter isNewClearingWithSourceAvailable
* `2621657cd` feat: Add logging to identify releases with corrupted attachments during license generation
* `73d0576c7` feat(rest): endpoint to get list of obligations depending upon obligation level.
* `24b71c5e6` feat: Update README.md with openssf scorecard badge

### Corrections
* `802013389` fix(openapi)!: add health endpoint to openapi
* `b39c71b5b` fix(Cloudant): Fix Cloudant document creation error by setting id and rev to null instead of empty string during Java object conversion
* `da677a677` Revert "fix(importCDX): Resolved unnecessary update of component fields"
* `8f9859955` fix(docs): fix OpenAPI docs
* `8164a1f48` fix(rest): Fixed the reference to wrong db for oauthclients
* `4918ecd85` fix(test): Remove unused invalid entries
* `7c4b647e9` fix(test): Remove unused invalid entries
* `ac410370c` fix: Enable back client library
* `c41cdedfc` fix: Ignore SECURITY.md on license check
* `ffd83c62f` fix(Project): Add missing properties in network response
* `849284e3b` fix(Project): Unset unnecessory data before store network into database
* `87bdf001e` fix(test): enable unauthorized request test
* `519496118` fix(Project): Fix vulnerability: Information exposure through an error message
* `48eb7437e` fix(User): Fix XSS vulnerability due to a user-provided value
* `89e67b7e9` fix(Rest): component attachment deletion while updating externalIds
* `c35e05fbd` fix: Create sw360oauthclients database
* `9cfb2c16d` fix(rest): Enhance the acceptRequest method to see the proposed changes in project/component/release pages.
* `342145702` fix: Restore target for Dockerfile
* `e18227af9` fix: Remove spotless dead code
* `ec6d2bc18` fix: Adjust pinned dependencies on Dockerfile
* `73e682053` fix: Update POI code to modern version
* `a2734ca50` fix(StepSecurity): Apply security best practices

### Infrastructure
* `8a0793ed5` chore(deps): bump org.apache.maven.plugins:maven-gpg-plugin
* `06426f8bb` chore(deps): bump keycloak.version from 26.0.6 to 26.0.7
* `385a8bc74` chore(deps): bump tomcat from `7ebc6c3` to `935ff51`
* `d24a5c32a` chore(deps): bump github/codeql-action from 3.27.6 to 3.27.9
* `e38177ad1` chore(deps-dev): bump com.tngtech.jgiven:jgiven-junit
* `7277d0815` chore(deps): bump org.apache.maven.plugins:maven-javadoc-plugin
* `e424549f5` chore(deps): update wiremock to 3.10.0
* `e35110da8` chore(deps): use updated wiremock
* `c5cbf16f4` chore(deps): bump org.apache.httpcomponents.client5:httpclient5
* `d59b81243` chore(deps): bump actions/cache from 4.1.2 to 4.2.0
* `e15aa510c` chore(deps): bump maven from `9ae8f00` to `85d505f`
* `97c483c04` chore(deps): bump net.minidev:json-smart from 2.4.10 to 2.5.1
* `862a08e73` chore(deps): bump maven from `f401172` to `9ae8f00`
* `e0bec4851` chore(deps): bump commons-io:commons-io from 2.17.0 to 2.18.0
* `668953ad0` chore(deps): bump org.mockito:mockito-core from 2.28.2 to 5.14.2
* `684e0703c` chore(deps): bump maven from `5a44dff` to `f401172`
* `b80aaa302` chore(deps): bump tomcat from `2ade2b0` to `7ebc6c3`
* `39bb1e985` chore(deps): bump ubuntu from `35b7fc7` to `80dd3c3`
* `f24cbc910` chore(deps): bump github/codeql-action from 3.27.5 to 3.27.6
* `0db57d021` chore(deps): bump ubuntu from `278628f` to `35b7fc7`
* `db32f3bb8` chore: Remove cache from java-setup action
* `03dda4438` chore(deps): bump org.codehaus.mojo:versions-maven-plugin
* `2a4c3c3a6` chore(deps): bump org.apache.maven.plugins:maven-assembly-plugin
* `92f05513f` chore(deps): bump org.apache.maven.plugins:maven-resources-plugin
* `1c3aefe32` chore(deps): bump jackson.version from 2.18.1 to 2.18.2
* `6d5b60f67` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `360f63268` chore(deps): bump docker/build-push-action from 6.9.0 to 6.10.0
* `75b9565a2` chore(deps): bump org.apache.maven.plugins:maven-dependency-plugin
* `8589b49b9` chore(deps-dev): bump com.github.tomakehurst:wiremock-jre8
* `b4362b73d` chore(deps): bump org.apache.commons:commons-lang3 from 3.12.0 to 3.17.0
* `c0f95baab` chore(deps): Fix Maven warning for deprecation values
* `067a3025e` chore(deps): bump org.apache.commons:commons-csv from 1.10.0 to 1.12.0
* `41da93540` chore(deps): Move versions to supperpom
* `2dfa4afdb` chore(deps): bump org.keycloak:keycloak-core from 26.0.5 to 26.0.6
* `90c1a4724` chore(deps): bump log4j2.version from 2.24.1 to 2.24.2
* `a2beaa41e` chore(deps-dev): bump net.bytebuddy:byte-buddy from 1.10.18 to 1.15.10
* `cca5c12a9` chore(deps-dev): bump org.ow2.asm:asm-commons from 7.1 to 9.7.1
* `ec4e041f6` chore(deps): bump springframework.version from 6.1.14 to 6.2.0
* `bb9225664` chore(deps): bump org.apache.maven.plugins:maven-enforcer-plugin
* `c4b75cf53` chore(deps): bump com.google.guava:guava from 32.0.0-jre to 33.3.1-jre
* `c3c75c7df` chore(deps): bump spring-security.version from 6.3.3 to 6.4.1
* `bca5bc337` chore(deps): bump github/codeql-action from 3.27.4 to 3.27.5
* `df9bf4801` chore(deps): bump actions/dependency-review-action from 4.4.0 to 4.5.0
* `eaf13a8d6` chore(deps): bump docker/metadata-action from 5.5.1 to 5.6.1
* `9bf808d70` chore(deps): bump org.apache.maven.plugins:maven-failsafe-plugin
* `a11f1830f` chore(deps): Update apache.commons-compress
* `3658d3970` chore(deps): bump org.apache.commons:commons-text from 1.10.0 to 1.12.0
* `6cd1da38b` chore(deps): bump com.tngtech.jgiven:jgiven-maven-plugin
* `36398cfbb` Update security.md file
* `ce6aa331c` Create SECURITY.md
* `a2a88dc79` chore(deps): bump step-security/harden-runner from 2.10.1 to 2.10.2
* `12bd1bf81` chore(deps): bump org.projectlombok:lombok from 1.18.34 to 1.18.36
* `4d336c6ad` chore(deps): bump jackson.version from 2.17.1 to 2.18.1
* `cce753580` chore(deps-dev): bump nl.jqno.equalsverifier:equalsverifier
* `6098b6723` chore(deps): bump com.github.package-url:packageurl-java
* `40ec24f69` chore(deps): bump tomcat from `a09d4c1` to `2ade2b0`
* `965ac8dc2` chore(deps): bump ubuntu from `99c3519` to `278628f`
* `49c3e574f` chore(deps): bump maven from `440a97a` to `5a44dff`
* `a91c6249c` chore(deps): bump httpcore5.version from 5.2.5 to 5.3.1
* `f2b202b7a` chore(docs): update the KeyCloak doc for 26.0.5
* `8f9492422` chore(deps): bump keycloak.version from 25.0.6 to 26.0.5
* `6239843ef` chore(deps): Adjust Maven dependency declarations
* `9fa14d2e3` chore: Remove pre-commit checkstyle in favour of maven solution
* `3f7153601` chore: Remove mave source plugin duplcation
* `3608ef514` chore(deps): bump jakarta.servlet:jakarta.servlet-api
* `1f7225b07` chore(deps): bump github/codeql-action from 3.27.3 to 3.27.4
* `952a11afd` chore(deps): bump com.ibm.cloud:cloudant from 0.9.1 to 0.9.3
* `dbf82f199` chore(deps): bump com.jcraft:jsch from 0.1.54 to 0.1.55
* `c972c7fc3` chore(deps): bump github/codeql-action from 3.27.1 to 3.27.3
* `6985820ec` chore: Update oudated migration Docker
* `ed71926a6` chore(deps): bump org.codehaus.mojo:build-helper-maven-plugin
* `1d148bf15` chore(deps): bump org.apache.maven.plugins:maven-scm-plugin
* `c72a1e2bb` chore(deps): bump tomcat from `7e26fc3` to `a09d4c1`
* `78bd70065` chore(deps): bump org.dom4j:dom4j from 2.1.3 to 2.1.4
* `dcfdc9e41` chore(deps): bump org.apache.maven.plugins:maven-jar-plugin
* `cc2f51ab2` chore(deps): bump com.google.guava:failureaccess from 1.0.1 to 1.0.2
* `a5ce63316` chore(deps): bump github/codeql-action from 3.27.0 to 3.27.1
* `01b30091c` chore(rest): reformat ModerationRequestService
* `56ab42369` chore(deps): bump com.google.code.gson:gson from 2.10.1 to 2.11.0
* `f2b110dd0` chore(deps): bump org.apache.maven.plugins:maven-source-plugin
* `29fdca6fb` chore(deps): bump org.apache.maven.plugins:maven-surefire-plugin
* `4d34c09d2` chore(deps): bump commons-io:commons-io from 2.16.1 to 2.17.0
* `a4be46a19` chore: update OpenAPI docs for ProjectController
* `7478bd81a` chore: fix OpenAPI docs for VendorController
* `e892e5ed4` chore: fix OpenAPI docs for DatabaseSanitationController
* `b330354f4` chore: fix OpenAPI docs for EccController
* `671f39337` chore: fix OpenAPI docs for UserController
* `f88c820b9` chore: fix openapi docs for LicenseController
* `d5068fdee` chore: fix swagger docs of ScheduleAdminController
* `4a88eba4c` chore(deps): bump tomcat from `e19f9ca` to `7e26fc3`
* `e84e66b03` chore(deps): bump org.springframework.security:spring-security-oauth2-authorization-server
* `038e12a64` chore(deps): bump org.jetbrains:annotations from 26.0.0 to 26.0.1
* `d026717e0` chore(deps): bump log4j2.version from 2.19.0 to 2.24.1
* `0bbf1392f` chore(deps): bump org.sonatype.plugins:nexus-staging-maven-plugin
* `c41a3d0dd` chore: Remove unused dead code
* `c120a4cef` chore(deps): bump org.glassfish.jaxb:jaxb-runtime from 2.3.9 to 4.0.5
* `34ab188c0` chore(deps): bump version.keycloak from 25.0.4 to 26.0.5
* `4bd5a97fd` chore(deps): bump poi.version from 4.1.2 to 5.3.0
* `bb84e6eb0` chore(deps): bump docker/build-push-action from 5.4.0 to 6.9.0
* `5901e9bac` chore(deps): bump ossf/scorecard-action from 2.3.3 to 2.4.0
* `b3de287b9` chore: Update pre-commit with latest versions
* `d4c57b195` chore: Extend gitignore
* `047bff839` chore(deps): bump org.json:json from 20231013 to 20240303
* `06a65cdc1` chore: Remove duplicate entries for vscode workspace
* `75971bd42` chore(scorecard): Update permissions on workflows
* `416c9a4e7` chore: Remove dead code from actions
* `0be1b1889` chore: No need validate for any of .github files
* `1f3193529` chore: Remove unmaintained and disabled workflow
* `f95b3b5da` chore(scorecard): Remove broad permissions allowance.
* `0f7167b7d` chore(deps): Update json
* `0ea6cfb3e` chore(scorecard): Create initial codeql.yml setup

## sw360-19.0.0-M1
This tag covers many corrections, bug fixes and features after the 18.1 release.
Version 19.0.0 is also the first release without the Front-end integrated, but
as a separate [sw360-frontend](https://github.com/eclipse-sw360/sw360-frontend)
project.

Major changes in the release includes:
* Removal of Liferay and related libraries, OSGi framework
* Unification of various backend packages from src and svd
* Support for Java 21 and Apache Tomcat 11.0.0
* Replace couchdb-lucene with couchdb-nouveau

### Credits

The following GitHub users have contributed to the source code since the last
release (in alphabetical order):

```
> afsahsyeda <afsah.syeda@siemens-healthineers.com>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Gaurav Mishra <mishra.gaurav@siemens.com>
> Helio Chissini de Castro <helio.chissini.de.castro@cariad.technology>
> hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
> Keerthi B L <keerthi.bl@siemens.com>
> Nikesh Kumar <kumar.nikesh@siemens.com>
> Rudra Chopra <prabhuchopra@gmail.com>
> Sameed <sameed.ahmad@siemens-healthineers.com>
> Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
> tuannn2 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with
reviews, testing, documentations, conversations or presentations.

### Features
* `c167bcca9` feat(rest): Endpoint to add comment on a clearing request
* `cd97b6154` feat(rest): Create new endpoint for schedule CVE and schedule attachment deletion.
* `00d70bcc5` feat(rest): get releases used by vendor
* `31b720b9e` feat(rest) : Rest end point for generate source code bundle
* `062a89290` feat(rest): saveUsages in project page
* `9751a2e1a` feat(Project): Add new endpoint for project's license clearing tree view (New GUI)
* `546d35b73` feat(Project): Import SPDX as dependency network
* `a18b053f5` feat(rest): Create new endpoint to download component template in csv format.
* `144ea5b81` feat(rest) : Move GenerateLicenseInfoFile rest end point to SW360reportcontroller
* `61ec9ac39` feat(REST): Exclude release version from license info
* `295f1cbff` feat(rest): fetch group list in project add and edit page.
* `e9ec8d8a7` feat: Make Java 21 default
* `cb99fc678` feat(ImportSBOM):Change naming convention of imported components
* `441fa7d85` feat(Project): Create new endpoint to serve list view of dependency network (New GUI)
* `7b4c534e3` feat(cloudant): use IBM SDK
* `09586fad6` feat(ektorp): remove ektorp from search handlers
* `af0262112` feat(lucene): nouveau integration
* `a019b468b` feat(keycloak-spis): Added the custom keycloak SPIs
* `3c453670d` feat(couchdb): Enable use of latest CouchDB with nouveau
* `8fdd93c86` feat(rest): endpoint to update a vendor.
* `bff430140` feat: Add CODEOWNERS to the repository
* `90ad3ea1c` feat(rest): Add additional fields in get clearingrequest endpoints.
* `771b965b2` feat(ComponentPortletandImportCDX): Validate VCS URL and sanitize GitHub Repo URLs during CDX import
* `99d0c80ed` feat(api): postpone moderation request action
* `af15a09e3` feat(rest): includeAllAttachments parameter in licenseInfo endpoint
* `66cac90c6` feat(CycloneDX): Make methods compatible with cyclonedx upgrade and update jackson version
* `9a15832c0` feat(rest): Endpoint to get comments of a Clearing Request.
* `ffbf1b183` feat(project): endpoint for vulnerabilitySummary page.
* `0d6908ab2` feat(project): Add necessary library dependencies required by rest code
* `acb1e54ea` feat(vscode): Add base Eclipse java formatter config file
* `a29d5b0c2` feat: Generate provenance and SBOMs on Docker images
* `8b6aa42cf` feat(docs): Remove old asciidocs support
* `fd0546244` feat: Update to Ubuntu 24.04 (Noble)
* `8f971f765` feat(rest): new endpoint for releases of linked projects.
* `5bd4cae83` feat(obligation): rest endpoint to update license obligations of the project.
* `3c40f09f2` feat(License): Add API Listing LicenseType and Add pageble for licenses, obligations
* `204ce2f02` feat: Add scorecard

### Corrections
* `9452b2b89` fix(cloudant): fix attachment creation
* `5bdef6d51` fix(pom): fixed the java version in kc module pom.xml
* `48e0f6c8c` fix(ImportCDX): VCS sanitization failing on characters like colon
* `dc18109b8` fix(Project): Fix project handler test with dependency network feature
* `5702dc595` fix(clearingState): making fossology report download configurable.
* `3f10b6856` fix(build): add the missing excludeReleaseVersion
* `69fcc6c9f` fix(servlet): complete migration javax to jakarta
* `3cad1c4aa` fix(UI): Add lang attribute to ReadmeOSS.html for generated license info.
* `77b801825` fix(keycloak-spi): Added the README.md
* `e43c3422a` fix(nouveau): fix nouveau query result
* `442ac94c7` fix(test): fix test cases with cloudant SDK
* `41e3d4605` fix(nouveau): extend nouveau connector as cloudant
* `cbcffd979` fix(cloudant): fix query builders
* `ced70a0e4` fix(cloudant): fix views
* `57f5b6908` fix(REST): Patch Release is causing the clearing state to be updated to NEW even if a Clearing is existing
* `5c4810a56` fix(backend): fix dependency for backend core
* `f0719b97a` fix(rest): Resolved null value returning for svm tracking status.
* `fe05d9f29` fix(rest): Update search API to return 200 status with empty results array when no match found
* `b0c11a1fb` fix(GenerateLicenseInfo): Generate License Info failing for releases having the same CLX
* `d6f630021` fix(rest): Ensure visibility field is case-insensitive
* `6a1408f50` fix(doc): fix OpenAPI doc for Search endpoint
* `83796a935` fix(rest): add requestClosedOn field in get clearingRequest_by_id endpoint
* `45a8137f3` fix: Update docker documentation to reflect current status
* `9dc2d6835` fix(rest): Enable back authorization and resource server with up to dat springboot
* `c493d83bf` fix(couchdb): Move setup data for single file and update compose to use as read only
* `c15e36cd8` fix(docker): Use Tomcat with Ubuntu 24.04 (Noble)
* `d655adc64` fix(rest): Add null check for linkedProject field if it is empty
* `77bdbf7f6` fix(rest): Add null check for linkedProject field to prevent Internal Server Error on GET request to fetch the linked projects of a project
* `5943127c6` fix(rest): Add code to update user details when creating a moderation request.
* `9777923f8` fix(docker): Reinstate docker builds
* `0265205b0` fix(docker): Update docker build to fit Ubuntu Noble and improved caching
* `293e025cf` fix(rest): Added JWT token convert to fix the issue with authorities
* `540f9baf1` fix(rest): Added the Oidc user info customizer and token customizer
* `1fb7bcf97` fix(rest): Add null check for linkedProject field to prevent Internal Server Error on GET request to fetch the linked projects of a project
* `3f6ae983b` fix(importCDX):Improve error message when PURL is invalid
* `3dfbb5538` fix(rest): Fix internal server error with 500 status code for link project to projects endpoint
* `f0e149422` fix(rest): Fixing pagination for endpoint '/packages'.
* `0d88cacc7` fix(rest) : Non uniform link format in attachmentUsage end point
* `fea2d4eda` fix(rest): Fixed the swagger issue
* `01218278d` fix(backend) : Product clearing report generated has strange numbering issue fix
* `da95be6e7` fix(rest): Added modifiedBy field in get package_by_id endpoint.
* `82ad83e70` Revert "fix(rest): Fixed the swagger issue"
* `cc38d07df` fix(rest): Fixed the swagger issue
* `51fabdfc2` fix(rest):Added code to resolve the server error while fetching a summaryAdministraion endpoint.
* `b262c4c82` fix(rest): Fixing the rest test cases
* `308ce540b` fix(rest): Added a missed field in package endpoint for allDetails.
* `8f0560c04` fix: Only publish test report on failures
* `f48e6d27b` fix: Thrift cache location
* `b69720c91` fix: Update thrift build to fix github caching
* `89f47fe05` fix(test): Proper build tests now without jump folders
* `4dd4f8aa7` fix: Remove wrong placed copyrights on commit template
* `f8dcd79f2` fix(test): Disable rest test to avoid chicken and egg integration
* `7ce112133` fix(github): restore pull_request_template.md

### Infrastructure
* `4e883a5a1` chore(deps): bump org.springframework:spring-context
* `7dd44a5fd` chore: Add maven validation on build
* `d086e9a71` chore(deps): bump org.keycloak:keycloak-core
* `2d90a9a00` chore(deps): bump org.keycloak:keycloak-core
* `bfd296052` chore(maven): deploy keycloak listeners
* `c71b0d5c4` chore(maven): segregate war and jar deploy dirs
* `d9b3edf25` chore: Add Tomcat 11 default for Docker
* `872c74ef1` chore(nouveau): catch exception for nouveau query
* `824504564` chore(docker): update compose with dockerhub image
* `3fc2e0976` chore(couchdb-lucene): remove third-party/couchdb-lucene
* `111a0fe88` chore(refactor): Refactored the models by adding Lombok
* `e3dccf3ee` chore: Reduce couchdb log level on docker compose
* `e3f3dab7e` chore: Update the license header checkfor CODEOWNERS
* `af056ef15` chore: Properly set components servlet as war file
* `27fddd182` refactor: Use the correct thrift image
* `56b63f065` refactor: Remove dead code comments
* `7b3fe9233` chore: CouchDB setup can't be read only
* `442970d4c` chore: Add color coding for sw360 project
* `30b6114f8` refactor(backend): Adjust component test call
* `9a09353af` refactor(backend): Disable ComponentImportTestUtils
* `a0369e0a3` refactor(backend): Allow test properties be configurable
* `b7d9941dd` refactor(backend): Fix licenseinfo test
* `2f24d0b3e` chore: Disable logging on disk for couchdb and configure authorization server
* `bc759edb4` refactor(backend): Restore webapps install
* `a9cff25ea` chore: Fix version dependencies
* `a81fe91dc` refactor(backend): Remove invalid recursive add-build-configuration process
* `a973a70f4` refactor(backend): Disable usage of Handlers by importer
* `2019328a3` refactor(backend): Adjust dependencies for subprojects
* `a5df30cbb` refactor(backend): Move svc-common to service-core
* `2e9b67182` refactor(backend): Create licenses-core shared library
* `d1f88af5c` refactor(backend): Move vulnerabilities shared classes to core
* `eaeb4e0e8` refactor(backend): Unify source tree
* `eec9f1557` chore(vscode): Increase memory requirements for language server
* `9dbbaf958` chore: Update README_DOCKER with proper commands
* `1bb1ce228` chore: Update couchdb user and password for scripts
* `86be40d49` chore: Ignore vscode directory
* `d1e1269b2` chore: Remove dead code
* `e8d6398cc` chore(docker): Fix syntax warnings
* `09517affc` ci(docker): Use correct thrift docker context
* `f10c1b0bb` refactor(docker): Adjust CouchDB configurations
* `714e16eac` ci: Minor quality control fixes
* `406b2eec2` chore: Remove pom duplicates
* `828c05a63` build(deps): bump urllib3 in /.github/actions/clean_up_package_registry
* `612bce6b7` refactor: Remove liferay deploy dir
* `0462eec98` refactor(project): Remove OSGI bundle plugin
* `51af9238f` refactor(libraries): Remove OSGI bundle from importers
* `d66d6f6db` refactor(libraries): Remove OSGI bundle from exporters
* `a305f5f08` refactor(libraries): Remove OSGI bundle from CommonIO
* `0507602ba` refactor(datahandler): Remove OSGI bundle
* `063c294e1` refactor(project): Remove log4j-osgi-support
* `8505587a3` chore: Remove unused buildnumber plugin
* `1eb27eb2c` refactor: Remove liferay build references
* `41e6951ea` chore: Remove unused spotless plugin
* `e2719816b` chore: Remove unused flatten plugin
* `2e04e949d` chore: Place enforcer plugin in correct place
* `712f7c057` refactor: Versioning update
* `474323658` chore: Update gitignore and ide settings
* `8d493bcd3` build(deps): bump requests in /.github/actions/clean_up_package_registry
* `f754535e4` chore: Ignore templates to check license
* `02824ef71` chore(project): Minor clenaups
* `8b68eff39` refactor(docker): Modernize docker without liferay
* `447c89c68` refactor(project): Adjust dependencies for Java 17 and Liferay removal
* `f7dc1d0f9` build(deps): bump certifi in /.github/actions/clean_up_package_registry
* `f8b201838` build(deps): bump org.springframework:spring-web from 6.1.5 to 6.1.6
* `83da48abc` chore(upgrade): skipped rest auth server test cases until its fixed
* `d31c5bd60` chore(upgrade): Resolving src-licenseinfo module test cases.
* `8a2688883` chore(upgrade): Added a patch for the java 17 related changes w.r.t couchdb-lucene
* `aa9422126` chore(upgrade): Authorization upgrade
* `a2a30f552` chore(upgrade): Upgrade to Java 17
* `d8d8ef585` chore(upgrade): Remove liferay
* `62829f44c` refactor(java): Disable some tests to easy migration
* `0cfdeada8` ci(java): Update to Java 17 as default and enforce it


## sw360-18.1.0-M1
This tag includes important corrections and fixes following the 18.0 pre-release. It is also the final tag with Liferay, as SW360 will use the SW360-frontend project (https://github.com/eclipse-sw360/sw360-frontend) starting from the next release.

### Migrations

For existing installations, a data migration is required with PR 1963. Please go to the readme file in scripts/migrations to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

Note: For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the DRYRUN variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
> Afsah Syeda <afsah.syeda@siemens-healthineers.com>
> Aftab, Farooq Fateh (ext) <farooq-fateh.aftab.ext@siemens-energy.com>
> Anupam Ghosh <anupam.ghosh@siemens.com>
> Akshit Joshi <akshit.joshi@siemens-healthineers.com>
> Eldrin <eldrin.sanctis@siemens.com>
> Gaurav Mishra <gmishx@gmail.com>
> Helio Chissini de Castro <heliocastro@gmail.com>
> Jens Viebig <jens.viebig@vitec.com>
> hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
> Keerthi B L <keerthi.bl@siemens.com>
> Nikesh kumar <kumar.nikesh@simens.com>
> rudra-superrr <rudra.chopra@siemens.com>
> sameed.ahmad <sameed.ahmad@siemens-healthineers.com>
> tuannn2 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features
* `4bfabe486` feat(rest) : Remove mail-request parameter and read from config file
* `96863d14c` feat(REST): Search package by purl and version
* `684d90117` feat(REST): Create clearing request for a project and move the preferred clearing date limit field out of Liferay"
* `fe044d00` feat(project): Added release field for licenseObligation get endpoint
* `70837b27` feat(rest): filter attachment usages in project
* `ea94202b` feat(license): Update Whitelist
* `af155858` feat(CR): Update clearing request state from AWAITING RESPONSE to PENDING INPUT
* `2bd2b2fd` feat(vscode): Add workspace java settings
* `8ceba8fb` feat(docker): Add test build using docker
* `944a7164` feat(rest): added pagination for vulnerability tracking status page.
* `70391d07` feat(rest): add license obligations to a project.
* `4f65386f` feat(obligation): endpoint to list license obligation table data
* `5fcb3533` feat(rest) : endpoint to list license obligations from license database.
* `240c73f3` feat(CR): Create a new Clearing Request state Sanity Check to perform sanity check before accepting a project
* `4bc56326` Revert "feat(CR): Disable Clearing Request creation for the projects which have linked releases without SRC type attachment"
* `71d3a470` Feat(User): Create new endpoints to Create/Revoke/List rest api token
* `d4820efc` feat(Rest) : Download license clearing report end point.
* `14fda713` feat(api): new endpoint /mySubmissions
* `cec7f4b7` feat(docker): Improve output of check_image script.
* `d7699485` feat(docker): Revamp docker build setup
* `2ddf76f0` feat(user): Enable API user endpoint by default
* `36a41cef` feat(Obligation): adding obligation type data in license obligation table.
* `44219a39` feat(rest) : Pagination for vulnerability tracking status
* `b925c0ab` Revert "feat(UI): enhanced date filter for open and closed clearing requests tab"
* `a3038447` feat(UI): enhanced date filter for open and closed clearing requests tab
* `9f9a1ffa1` feat(UI): Add an info button in the create CR page
* `b98d346a4` feat(UI): Add clearing type column in closed clearing request tab
* `b6aa50650` feat(Project): - Extract license from all releases in dependency network when download license information of a project - Generate source code bundle from all releases in dependency network when download Generate source code bundle for a project
* `49f5486fa` feat(rest): endpoint to link sourceProject to list of projects.
* `1ab14350b` feat(CR): Disable Clearing Request creation for the projects which have linked releases without SRC type attachment
* `bcd600c26` feat(User): Add new endpoints to get/update requesting user profile
* `3cb73c19f` feat(rest): Create new endpoint to unschedule all services.
* `83a2b3a28` feat(license): Listing obligations by license
* `8a9c407e8` feat(license): Fix Update License isChecked
* `89a75f815` feat(project): Update ghactions workflows deps
* `849e10a0c` feat(obligation): Add api listing obligations by ObligationLevel
* `3ec2cb129` feat(rest) : Rest end point for releases by lucene search
* `7ccba71d5` feat(project): Setup Sonatype publishing
* `c0fb731c4` feat(license): Create API Export License
* `141e24bab` feat(Release):Upload Source Code Attachment to Releases through a Scheduled Service
* `c7c33c78f` feat(rest): adding pagination for listing vendors endpoint.
* `c805ff90f` feat(rest) : Adding or Modifying fields to project summaryadminastration page
* `6a89beabc` feat(Script): Delete MR's for a specific user
* `adc862038` feat(license): Create new api update license

### Corrections
* `dfabecd2c` fix(importCDX) : Fix package's linked release updation when an SBOM is imported
* `3de514387` fix(project): adding project owner field in project get endpoint.
* `c31464972` fix(api): throw 409 if last moderator
* `219792b1` fix(importCDX): Resolve incorrect package/release count in import summary
* `6d9f3620` fix(rest): Create a new endpoint for dataBaseSanitation.
* `ae997be2` fix(project): Update outdated Github actions
* `cb02b200` fix(sw360): changing mkdocs version
* `0c9523fb` fix(REST): Improve error message handling for CycloneDX sbom import using REST API
* `df735e9b` fix(Release): Updating the license overview in the summary page
* `e5ac9278` fix(SRCUploadService): Source upload should work for release versions having alphanumeric characters
* `fa42d204` fix(api): provide typeMasks name as Optional type
* `6e36abbb` fix(api): check project modifier before embedding
* `3beff049` fix(Project): Fix bug Expand Next Level and Collapse All button are hidden when click on sort icon
* `5112980f` fix(urlEncoding): url encoding.
* `fe0a4408` fix(Release): Add embedded other licenses in release response
* `d4a8be84` fix(importCDX): Packages without VCS in SBOM having VCS in SW360 are not getting linked to project
* `8af9bd5e` fix(importCDX): Add check for existing comps and package using case-insensitive comparison of vcs and purl
* `ee3ed068` fix(Liferay): Fix bug cannot access oauth client page when import lar file
* `edc9320c` fix(rest) : attachment usage type fix in response
* `49be7428` fix(importSBOM): Remove the invalid characters appearing in import summary message for invalid packages list
* `5a726764` fix(rest): create endpoint for search by userName using lucene search.
* `ff068133` fix(rest): Added releaseId in recentRelease and release mySubscription.
* `87a14f7a` fix(Rest): Added status for mysubsciption in component.
* `d28843c2` fix(docker): Fix broken binaries context inclusion
* `16475d70` fix(rest) : create new endpoint for cleanup attachment.
* `0950a2ca` fix(script): update modifiedBy/modifiedOn project fields.
* `67696a9f` fix(department): Division by zero caused by bad default value for interval
* `9703661d` fix(rest): Added primaryRole and secondaryDepartmentRoles fields for user endpoint.
* `fba0d8e5` fix(rest): Added modifiedBy field in project search by id.
* `178813e5f` fix(docker): Adjust local naming for docker images
* `b55372562` fix(thrift): Add proper version to build
* `34765dd80` fix(thrift): Follow link download step
* `ef5cc0142` fix(database): Restore reading environment database vars
* `8aaf95734` fix(UI) : Issue fix for vulnerability not displaying for project
* `c63023c4d` fix(release): modify the externalId query parsing
* `6a6cb33b5` fix(docker): We have been using wrong Java version
* `625ffcfa1` fix(release): revert external id query parsing
* `222879a9e` fix(rest): error handling when user dont have sufficient import permission
* `d619c5121` fix(Table): Fix error of hiding attachment table content when clicking sort
* `ef83441df` fix(moderator): show message when only moderator choose remove me option.
* `590a2b3ad` fix(docker): Remove deletion that invalidate image
* `2fe147f09` fix(rest): create new enpoint to check server connection.
* `47d14b158` fix(script): Fix migration script not working with python3
* `0d535c386` fix(config): Correct file number
* `0f9d9b85a` fix(rest): create a new endpoint for fossology in admin tab.
* `5b9f10921` fix(script): Fix incorrect numbering for migration scripts
* `0f9d31974` fix(couchdb): Add config entry to disable couchdb cache
* `451948a79` fix(javadoc): Remove invalid link reference
* `05c2445fa` fix(lib): Add meta information to enable publish
* `b5f6cb469` fix(importCDX): Update failed component creation error message
* `6e1964a40` fix(rest-fossology): applied changes for upload endpoint
* `5a83fe2c9` fix(RequestsPortlet): Unable to reopen CR, Open Components to display open releases, clearing progress to show percentage
* `2fdd5f4c5` fix(Rest): Allowing search for releases using externalIds
* `d9fce216f` Fix(package): Fix issues api for package - Cannot unlink orphan packages from the project - Cannot link a package to a release without any package - Handle message when package with same purl already exists
* `02d84be81` fix (rest) : rest api created for component search by lucene search

### Infrastructure
* `e71c5e53f` Revert "build(deps): bump org.apache.commons:commons-compress"
* `42ed65ee` chore(deps): Update json to version 20240303
* `cd53eed2` refactor(deps): Update new codebase library
* `8fca0929` chore(license): Ignore checks under templates
* `73ea0cf3` chore(templates): Second batch of bug report template updates
* `f375af4f` chore(templates): Update outdated bug/issue templates
* `a28f3ce3` build(deps): bump idna in /.github/actions/clean_up_package_registry
* `2d907549` build(deps): bump org.apache.commons:commons-compress
* `4d87a2bb` build(deps): bump org.bitbucket.b_c:jose4j in /rest/resource-server
* `7ee06367` build(deps): bump org.springframework.security:spring-security-core
* `737a1320` ci(docker): Use external action to reduce maintenance
* `d9341ee28` chore(package-portlet): package-portlet enabled for default installation
* `ecb30a34d` Update build status
* `7d3511146` build(deps): bump com.jayway.jsonpath:json-path from 2.8.0 to 2.9.0
* `8b5428d92` docs(api): add OpenAPI docs for /vulnerabilities
* `27dc3d8bb` docs(api): add OpenAPI docs for releases
* `72a99c897` docs(project): response codes DELETE /projects
* `1c3f70f8e` chore(javadoc): Fix javadoc entries as requirements to publish in sonatype


## sw360-18.0.0-M1
This tag covers many corrections/bug after the 17.0 release and multiple new endpoints to support sw360 UI project.

### Migrations

For existing installations, a data migration is required with PR 1963. Please go to the readme file in scripts/migrations to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the DRYRUN variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
> Abdul Kapti <abdul.kapti@siemens-healthineers.com>
> afsahsyeda <afsah.syeda@siemens-healhtineers.com>
> Anupam Ghosh <anupam.ghosh@siemens.com>
> Dinesh Ravi <dineshr93@gmail.com>
> Eldrin Sanctis <eldrin.sanctis@siemens.com>
> Gaurav Mishra <gmishx@gmail.com>
> Helio Chissini de Castro <heliocastro@gmail.com>
> hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
> Keerthi B L <keerthi.bl@siemens.com>
> Kouki Hama <kouki1.hama@toshiba.co.jp>
> Le Tien <tien1.le@toshiba.co.jp>
> Muhammad Ali <alimuhammad@siemens.com>
> Nguyen Nhu Tuan <tuan2.nguyennhu@toshiba.co.jp>
> Nikesh kumar <kumar.nikesh@simens.com>
> rudra-superrr <rudra.chopra@siemens.com>
> Shi Qiu <shi1.qiu@toshiba.co.jp>
> Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
> Tien Le <tien1.le@toshiba.co.jp>
> tuannn2 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features
* `e9a9f308b` feat(rest): Adding pagination for ecc info of releases for a project.
* `c0db06a68` feat(rest) : Adding pagination for listing users endpoint.
* `acc553b14` feat(rest): endpoint to get attachmentUsages for a project.
* `bb0d01fd5` feat(rest): endpoint to get license clearing count for a project.
* `bc5ae7d1b` feat(rest) : Add enableSvm field in response to projects api
* `130ed2585` feat(importCDX): enhanced sw360 CDX importer
* `754ba96a7` feat(CreateCRandRequestsPortlet):Added new field Clearing Type for CR and Additional columns in Open CR table
* `b89bde7b9` feat(Rest): Modifying the document for search endpoint
* `ec750b824` feat(bug) : Download release attachment fail issue fix
* `f629a0d3f` feat(rest) : End point for export vendor spreadsheet
* `930ef1d13` feat(docker): Add option to specify cvesearch.host at build time
* `f4febd954` feat(release): Fix response api get single release with costDetails
* `70141590c` feat(rest): API to get vulnerability tracking status
* `03aaa6985` feat(Rest): New endpoint allow load assessment summary information of release
* `8c2e71b85` feat(ui):enable to bulk delete component/releases for admin SW360
* `266aeac3d` feat(REST): Add restricted project counter for component and release usedBy API
* `ca0ef31f2` feat(rest):Update API Create Release with Cost Detail
* `1974005e2` feat(ui): Added collapse and expand icon for all the tabs
* `16dae1a4a` feat(rest): API to get vulnerability tracking status
* `afe118d96` feat(Rest): New endpoint allow load SPDX license info from attachment of release (ISR, CLX, CLI)
* `a330fde1e` feat(rest): Update release with attachment info
* `ba6c743f5` feat(ui) : Add changelogs for license pages
* `d369c73e3` feat(rest): Update API create Release with Moderator, Contributor, CpeId
* `c9c37b94d` feat(rest): Update API create Release with LinkedRelease
* `d7b52f53e` feat(rest): Add Information Vendor to response Get release detail
* `4449e6017` feat(liferay): Export private pages include package portlet
* `7c57b8081` feat(rest): Add information user change status attachment when edit component by API
* `d25d35ce3` feat(Project): New configuration make project and releases relationship more flexible
* `de4125bb4` feat(debug): Add Tomcat manager to docker
* `fd13d1943` feat(rest): listing license clearing info of a project.
* `cc9291d68` feat(CycloneDX): support CPE in import and export
* `42f44107f` feat(rest): Update Component with attachment
* `d8c594628` feat(REST): New endpoint to write SPDX license info into release
* `d356bc022` feat(UI): Package Portlet Signed-off-by: akapti <abdul.kapti@siemens-healhtineers.com>
* `6aa0b8d7e` feat(rest) : asynchronous end point for report download
* `4d4c863ad` feat(RequestsPortlet): Added On Hold value for request status and Next/Last 15 days filter
* `fd159f302` feat(Components): Add a new field VCS/Repository URL for components
* `be9e5f5bb` feat(rest): New Endpoint create attachment
* `34e2d9e77` feat(Rest): Rest API allow to re-generate fossology report
* `f4432c98b` feat(rest):Adding new fields to get list of project vulnerability
* `efbe761f5` feat(ExportSpreadsheet): Add project and release ID to the exported excel
* `b7740902b` feat(ProjectObligationsEdit): Save comment and status fields on edit
* `a7bc2969c` feat(rest):New end point for my components
* `a4e7f6808` feat(REST): New endpoint split components
* `447143b8e` feat(rest): To list linked projects of sub-projects.
* `ed7f4e237` feat(Department): New function for Department Management
* `662a05977` feat(rest): new endpoint merge component
* `1bf157600` feat(UI/REST): CycloneDX SBOM Importer & Exporter
* `e8f6e6b26` feat(rest): update response API Get a single release
* `57b02aa29` feat(REST): Update response endpoint get attachments by release
* `410184928` feat(ECC):Added pagination to ECC release list
* `b6d58b979` feat(ui): add note filed in license page
* `f14f9b0e4` feat(rest): update response API Listing users
* `c27a2fe35` feat(rest): update response API Listing vendors
* `9bd7869f4` feat(update): update response api get single component
* `90c59acb4` feat(rest): modify moderation requests
* `8e71c959c` feat(ci): Use actions java setup instead of standard packages
* `037acd41b` feat(ci): Use actions java setup instead of standard packages
* `a7af308fa` feat(ci): Update build and test to accept dispatch
* `669d6f98b` feat(rest) : api to get count of projects
* `1c4b223f8` feat(update):update response api get attachment by component
* `e6374e820` feat(api): create new endpoint import bom for component
* `462675325` feat(api): create new endpoint update vulnerabilities of a release
* `4dbc8705a` feat(api): create new endpoint update vulnerabilities of a component
* `bc368f203` feat(REST): Endpoint for Download Attachment Bundle of Release
* `764a24c6c` feat(api): Endpoint get release overview by component
* `391c006e6` feat(REST): Endpoint for Download Attachment Bundle of Component
* `96a032814` feat(api): endpoint get vulnerabilities of a component
* `d10048956` feat(rest): new endpoint `/moderationrequest`
* `e682a50fa` feat(spdx): Added support for pasring of SPDX-2.3 (ISR) generated via fossology
* `b7710e630` feat(lucene): Modify pom to generate proper war from couchdb lucene
* `53236b590` feat(libs): Add couchdb-lucene as third party
* `84e098774` feat(project): Prepare to introduce thirdparty libraries
* `c80f75908` feat(rest):Components with all details Rest Api doc updated
* `b32e90154` feat(REST):Endpoint for sbom import
* `249f48f49` feat(SPDX): Making new tab in component release pages for showing SPDX/SPDX Lite data #1240
* `9d566af03` feat(rest):New end point for my components
* `53c8d85da` feat(clearing): Improved cloud backend clearing
* `2e0732a2b` feat(rest): Added basic username and password based authentication
* `4f171a659` feat(rest): optimize fetch project
* `729207997` feat(EditCR): Admin will be able to reassign/edit the Requesting User of CR
* `56096f24a` feat(ProjectUI):ExternalIds and Additional Data fields in Export Excel
* `7b84b0e4f` feat(api): get vulnerabilities from relase by api
* `aafc95808` feat(rest) : Update data without moderation request And This features' a configurable setting
* `73ba7012d` feat(docker): Use main Maven docker image
* `d6555a370` feat(rest): endpoint for linked projects.
* `e20d7bf06` feat(rest): new endpoint /releases/recentReleases
* `c5aea6f4e` feat(rest): newendpoint /components/recentComponents.
* `d707d7b53` feat(rest): new endpoint `/projects/myprojects`
* `0f95fd368` feat(project): Added Email functionality for individual project spreadsheet export
* `ff92cd956` feat(ProjectUi): Enable Release with only one non-approved CLI for 'Adding License Infor To Release' and 'Displaying Obligations' (#1764)
* `f5daadb6e` feat(Search): Added restricted search (#1797)
* `df0a6a123` feat(ui): Add banner to broadcast messages (#1830)
* `d4cd90f67` feat(Project): Added Vulnerability Summary Tab in Projects.
* `ca1da16fe` feat(ProjectsUI):Changed Expand All To Expand Next Level and added alert message
* `b682060ae` feat(Advance Search): Provided an 'Exact Match' checkbox in Advance Search that inserts (") around  search keyword
* `b0ccdc480` feat(ci): Add thrift binary to cache
* `95009d35f` feat(project): Add pre-commit and spotless
* `eabbb0053` feat(svm): Publish SVM codes to Community

### Corrections
* `5e48f83b2` fix(importCDX): Remove view BY_VCS_LOWERCASE and BY_PURL_LOWERCASE
* `e94d9c729` fix(Moderation): Fix bug could not open Release and Component moderation request
* `45b317d86` fix(rest): adding additional fields to rest response for linked projects.
* `4e329b464` fix(license): Update Response api for single license and Add rest-docs api create license
* `d261f70e5` fix(rest): Added new endpoint for LicenseType in admin tab
* `41d735f9a` fix(package): Can't link project to package
* `1debd1e2c` fix(REST):Get Component failing for names with space
* `521835e38` fix(UI) : Added code to import the upload license in admin tab
* `f748c7cba` fix(package): Create package by API can't link release
* `eb7efb3f9` fix(rest): create new endpoint for import OSADL information in admin tab.
* `23242daaf` fix(importCDX): Resolved unnecessary update of component fields
* `976f0ffeb` fix(rest): Added new rest endpoint for upload license in admin tab.
* `fbd924cdd` fix(Package): Can't create a new Package by API
* `08962f93c` fix(rest): New endpoint to download archive files in admin page
* `f49e6d372` fix(db): clean-up closed moderation requests.
* `c0dbccfd5` fix(lar): Remove old lar files that are usable only for old releases
* `67f8d9f5a` fix(OAuthClient): Fix Can't show OAuth Client page
* `de67119ae` fix(rest): create new endpoint for import spdx information in admin tab
* `c2a9ee24a` fix(GUI): Fix edit dependency network GUI broken
* `91b768595` fix(rest): Removed the copyright text from RESTAPI docs
* `9d37c4993` fix(rest) : Modifications to improve GET result speed
* `3bf53a1a3` fix(docker): Use the recommend fix fro Liferay x Java
* `5a1ba6145` fix(UI): Added code to load moderation documents in request tab
* `5fcb2b303` fix(sw360Build): build failing because of invalid CEN header
* `7c8f8d24b` fix(rest):new endpoint to delete all license information in admin tab
* `9f7859184` fix(lucene): Use old javax.servlet
* `5f1e3d0ce` fix(OSADL): Add missing obligation rules
* `b70be52a6` fix(rest): API create component's businessUnit is always set as the user's department
* `ec4c39e06` fix(doc): remove merge conflict notation
* `7b0938a6b` fix(Export): component.visibility.restriction.enabled option works incorrectly with the Export feature in Cyclone DX
* `c0df9334d` fix(Rest): Allowing search for components without encoding
* `475b4b437` fix(UI):word correction of Initial use scan in attachment type
* `f29de2b1c` fix(rest): show linked project in project summay tab
* `f237ecdb6` fix(Rest): Allowing search for externalIds without encoding
* `5cdd364eb` fix(rest): fix test rest api of component
* `ded850d7c` fix(UI): Sorting release verions in drop down menu when inspecting component.
* `c4079d9a0` fix(Rest): Add clearing information in release response
* `04c64a580` fix(rest): Missing moderators field when creating component using API
* `9d79b2896` fix(rest): Added endpoint url for summary and administration page info
* `81b6ca3a7` fix(readme): Add Information of python2 to python3 change when running file migration scripts
* `b02f90ec2` fix(update): Update the migration readme file
* `3f7349f78` fix(db): Data Quality and reduction of storage.
* `42ffce89d` fix(test): Add missing test deps
* `b6303eccc` fix(deps): Normalize spring-web and spring-boot versions
* `bada732d8` fix(rest): Add Description field for myProjects and myComponents in homepage.
* `19325b333` fix(lucene): Restore original portlet naming and configs
* `e3df30e53` fix(docker): Restore document_properties volume
* `ed87dde0b` fix(docker): Enable cache deps downloads in volume
* `5ce0d0788` fix(license): Fix attachment type when importing SBOM
* `262d0cad6` fix(EditCR): Not able to edit CR
* `2bcb6185e` fix(docker): Remove clucene build
* `bd39f4fa5` fix(sw360): Add sw360 adapt patch by default
* `53236b590` feat(libs): Add couchdb-lucene as third party
* `9811edf59` fix(update): Updating sw360.propertiy file is missing when using SPDX Document Tab
* `e1dd33f43` fix(rest): added endpoint for release subscriptions
* `6479d8894` fix(libs): Normalize json versions
* `c2844e30c` fix(deps): Revert httpcore and fix httpcore and spring-boot
* `d4e4ac764` fix(deps): Update to current httpcore5 release
* `96387f9c7` fix(cache): Key was invalid due file not exists and hash attempt fail
* `43a07df64` fix(ci): Cache now use the right naming
* `b42ea4fd3` fix(versions): Normalize javax.activation version
* `61c0a1b7c` fix(docker): Remove couchdb-clucene from the slim jars
* `fdbc8c360` fix(docker): Adjust config defaults
* `c923fa847` fix(component_gui): Can not load component detail page with long additional data text
* `d8b9d77f6` fix(UserSearch) : Modified the user search operation (#1858)
* `b54169f09` fix(projectExporter): Added Project visibility in project exporter spreadsheet
* `8c454efb6` fix(config): Couchdb configs not like double commas
* `b7d2f7a46` fix(docker): Update docker-compose.yml
* `470b70788` fix(docker): Move to the new Github org
* `2a9bffa4f` fix(rest): componentType field  will show when allDetails true in release
* `59ebfdcf0` fix(UI): Attachments tab not loading in UI
* `f81243c40` fix(docker): Fix couchdb default setting
* `48f688e1b` fix(docker): Change maven version from 3.8.7 to 3.8.8
* `cd4293f97` fix(api): deletion project returns 500 error and API doc of link release to release makes ambiguous
* `dd6f60218` fix(rest): disable URI encoding in search by external ids in release
* `aecc19141` fix(rest): endpoint api/projects does not return all projects
* `5514b4e38` fix(language): Fix the properties file and add some other needed files for Chinese language support
* `3ff6f65bd` fix(rest): Added endpoint for mysubscriptions for component
* `d6da8a919` fix(rest): Added endpoint for release subscriptions
* `2a0395256` fix(ProjectUI):External Id not visible in Vulnerability Tracking Status
* `c596d6094` fix(vulnerability): apache commons-text vulnerability CVE-2022-42889 #1864
* `949288618` fix(project): Update Apache commons-text
* `27d5fc011` fix(db): Deactivate email notification of user not belonging to a domain.
* `1af7ecb1a` fix(LiferaySetup):Website not loading after removing BannerMessage Field
* `63e2fef1d` fix(rest): Api endpoint /components/usedBy returns 500 when component not have any release.
* `e66363183` fix(UI): Error when creating/editing duplicate project/component/release
* `c28bac8e8` fix(ui): support Vietnamese language in Obligation page
* `2d20226e7` fix(Script): Modified script such that it removes trailing and leading whitespaces of components and releases and additonally  link releases of duplicate components
* `3b7269f6d` fix(vulnerability): Script to repair release vulnearability relations
* `92b18eaaf` fix(UI): Added EnableSVM field in project exportspreadsheet
* `9f277825b` fix(attachmentUploadModal):Progress bar will be visible only after clicking on the upload button
* `0a59109e9` fix(rest): Reuse centrally created thrift client
* `92f3c42f0` fix(pre-commit): Do not run clean/build
* `3cc8b6293` fix(ci) : Change maven version from 3.8.7 to 3.8.7
* `27e14e70b` fix(UI) : Added Created on in project export
* `799d2f789` fix(UI): ISR which will make the SW360 Release status as Scan Available
* `09c126967` fix(UI): unset few field while create a duplicate in project and component
* `5d9c3024b` fix(UI):remove deactivated users from moderators list
* `790c7ae9d` Fix(REST): Add COTS details information when fetch a single release that has component type COTS
* `3cd88e009` Fix(Search): Fix bug can not show result with special character and can not search Obligation
* `776c9b3ff` Fix(Rest): Add more information in get components response (support New GUI)
* `ce6f9e616` Fix(Project): Can't disable CR based on Japanese group
* `d80822818` Fix(Project GUI): Fix bug missing obligation text when change status or comment of component, project, organisation obligation in project edit
* `67dff9e27` Fix (REST): Fix bug do not set businessUnit automatically when create component. Get all components always return visibility EVERYONE.
* `b6bfa4258` Fix(REST): Fix bug update project without vendor information will remove vendor of project

### Infrastructure
* `265fb1953` ci(fix): Ignore requirements.txt files in testForLicenseHeaders
* `6be2c6f79` build(deps): bump org.json:json from 20230227 to 20231013
* `d630785b1` ci(fix): Missing code checkout on clean workflow
* `0b713d8af` refactor(docker): Improve docker build and deployment
* `9f71e11a7` docs(openapi): add OpenAPI doc for Obligation, Package and Report
* `c315c0b7a` docs(openapi): add OpenAPI doc for License and Moderation
* `8194286af` docs(openapi): add OpenAPI doc for ComponentController
* `05a27600a` Update build_and_test.yml
* `5410eefc5` Update README.md
* `606d9b353` Update README_DOCKER.md
* `1a534db4d` docs(openapi): add docs for attachment
* `98e10d47f` docs(openapi): add docs for vendor, user, search
* `ac8e9d10f` docs(rest): generate OpenAPI docs for Project
* `561687678` chore(docker): update maven version
* `c3492c322` chore(deps): bump guava from 31.1-jre to 32.0.0-jre
* `a9821a634` chore(thrift): Prevent datahandler recompile all the times
* `1d15e7741` chore(deps): Update thrift version
* `f5c86b9d9` chore(deps): bump jose4j from 0.7.9 to 0.9.3 in /rest/resource-server
* `1d3cd248b` chore(rest): Making endpoints configurable
* `cd6d5cfed` ci(cache): Give GH_ACTIONS permissions to reach cache
* `21833c85c` ci(cache): Give GH_ACTIONS permissions to reach cache
* `baaa882f8` ci(docker): Improve cache mechanism
* `ae2b667f7` ci(secrets): Fix the new secrets loading mechanism
* `651c67680` ci(cache): Fix thrift cache miss
* `f6d40b3e6` ci(project): Update pre-commit and ci hooks
* `5081686ca` chore(action): Cache maven dependencies
* `8937ec88b` Update(Vulnerability): Improve the function of API to delete vulnerability and relation of vulnerability with release
* `b41273dec` chore(migration) Avoid null pointer on script 048_add_component_businessunit.py
* `a49191fb7` upd(ci): Reduce the intermediary docker builds for Midnight daily


## sw360-17.0.0-M1
This tag covers many corrections/bug fixes after the 16.0 release.

This release provides features, muliple bug fixes for release 16.0, for example, new REST endpoints, improved docker script and fixes related to liferay-7.4.

### Migrations

For existing installations, a data migration is required. Please go to the readme file in scripts/migrations to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the DRYRUN variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
Abdul Kapti <abdul.kapti@siemens-healthineers.com>
afsahsyeda <afsah.syeda@siemens-healhtineers.com>
Anupam Ghosh <anupam.ghosh@siemens.com>
dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
Eldrin <eldrin.sanctis@siemens.com>
Gaurav Mishra <gmishx@gmail.com>
Helio Chissini de Castro <heliocastro@gmail.com>
Jaideep Palit <jaideep.palit@siemens.com>
Kouki Hama <kouki1.hama@toshiba.co.jp>
Muhammad Ali <alimuhammad@siemens.com>
Nikesh kumar <kumar.nikesh@simens.com>
rudra-superrr <rudra.chopra@siemens.com>
Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
tuannn2 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features
* `a20704c7` update(lang): add chinese lang property file
* `f9d23047` feat(MailApi): enable control over trusting the email host
* `3707569d` feat(rest): new param (allDetails) added in component call to get more details of component
* `65011f18` feat(UI): Applying sorting on release versions in drop down when inspecting a component.
* `c8597b45` feat(SPDX): Upgrade tools-java library to support SPDX 2.3 format
* `684d3c6a` feat(ProjectUI):License Info In the Spreadsheet Exported from Project License Clearing
* `111d5876` feat(RESTapi): created new endpoint for clearingrequest and modified existing endpoint payload
* `8cb48cd8` feat(AdminUI):Changed the title of the button in Edit Client modal to 'Update' from 'Edit' and set the validity to 'Days' by default in OauthClient
* `e6a81fe0` Feat (Vulnerability): Improve add/update/delete vulnerability APIs implement add/update/delete vulnerability by GUI
* `e9b035f2` feat(buildsystem): Rearrange dependencies and deployments
* `b4c14975` feat(CRUI):Change CR state 'On Hold' to 'Awaiting Response' & edit PreferredClearingDate
* `35d9e021` feat(docker): Move deps script outside docker build
* `db5176ab` feat(deps): Update shared slim script to have a txt file with libraries
* `4596f06d` feat(SPDX): Use new SPDX library (#1496)
* `d6ba4c07` feat(docker): Improve docker size and build time
* `467edfba` feat(UI):Made the table header collapsable in wherever possible
* `1550e909` feature(ui) : select your group in Project page by grid
* `3b4e36c7` feat(search): allow searching for external ids
* `27869c8a` feat(ProjectUI): Load License info header text based on project group

### Corrections
* `93363bd7` fix(dependencies): Update okhttp and httpclient versions
* `35ea249b` Fix(Vulnerability GUI): Fix bug cannot load vulnerability view page
* `b131a5bc` fix(ProjectUI):Stale data displayed after using the Group filter in Project Advance Search
* `2cd58b9f` Modified the check so that searchQuery is considered when submitSearch is empty
* `01eecf3a` fix(ProjectUI): Changing Project group should update CR
* `4ca47851` fix(REST): Save otherLicenseIds while patching Release - 1735
* `e97c8188` fix(UI): Added new column in exprot spreadsheet in project tab
* `ae77534c` Fix(Obligation): Fix bug can not add/update Admin Obligation and import OSADL
* `06b741b0` fix(SPDX): import SPDX licenses with new SPDX library (tools-java 1.0.4)
* `5d86c067` fix(moderation_request): Added a check that if documentId is null then ignore
* `ac308a5d` upd(CI/CD): Build and test only during the PR.
* `7da2858a` upd(docker): Fix wrong branch
* `42cce1a6` upd(docker): Publish push to main commits
* `d0432233` fix(script): Script to remove trailing and leading whitespaces from component names
* `4f7fd085` fix(ProjectUI): Multiple alerts when there are same linked projects
* `f6c22e52` fix(PreferencesUI):Read Access has to be checked before Generating token
* `920d1281` fix(docker): Deploy libraries in correct place
* `1564ab79` upd(doc): Update docker documentation related to redirects
* `5c9e7845` upd(docker): Improve docker build and github actions
* `7bcb75db` upd(docker): Improve github actions pipeline
* `03e665ec` fix(docker): add missing dependencies
* `b679b883` fix(UI): Unresponsive UI & top align session message
* `68f171f5` fix(UI): Added code to show the project list in component tab
* `8312a8e6` fix(UI): Text field is blank while ExportSpread in licenses
* `05b9c5f0` fix(User): CountryId does not exists while creating user with new Organization
* `e0059eec` upd(docker): Push sw360 docker image to registry
* `429b6b73` fix(UI): Default behaviour of write access checkbox restore
* `5ffcda69` fix(Project and Component UI): Formatting issues and the type of files that can be uploaded in Import SBOM MOdal are limited to rdf now-783
* `32ea05fe` upd(buildsystem): Move away build-configuration
* `8c09cfa1` upd(deps): Update jackson versions
* `b7757326` Fix(ProjectUI): Fix bug when editing obligations in a project.
* `46e2b73d` fix(CouchDbView): Improve couchdb view performance
* `282298e0` fix(Docs): Fixed REST and MkDocs generated issue
* `9a1dcb48` fix(ecc): Reset Ecc Fields when Component type is changed.
* `a5ece957` upd(sanitize): Remove lib prefix from datahandler
* `ca8b2efc` "fix(rest): Added code for to Update the REST-API documentation for Definition of Manufacturer on project level
* `14103917` fix(ComponentUI):HTML encoded character in Vendor field
* `01448d74` fix(scripts): Sanitize scripts
* `13753dbf` upd(ghactions): Fail fast with the license checker without setting a full blown system
* `b365744e` fix(bnd): Restore original bundle
* `8682aa42` fix(docker): Dependencies need to be deployed
* `aa4b625e` upd(docker): Move versions to separate file and update dep script
* `9d3e9b3f` fix(versions): Update commons lang to correct last version
* `7ee69887` fix(SBOM): Fixed Component type is not being set when components are created by importing SBOM
* `db359094` fix(ecc): Script to change ECC status in Release
* `daa15a90` upd(thrift): Use only provided tarball to generate resources
* `932987bc` fix(maven): Update commons-logging to equal versions
* `d9f594ec` fix(maven): Update commons-codec to equal versions
* `41450708` fix(liferay): Use unique versions for same dependencies
* `5acd4ecb` fix(maven): Use unique versions for same dependencies
* `de429b3f` bug(docker): Fix share location of jar files
* `5e0a30cd` fix(ui): Fixed lar file to add missing widgets(Oauth Client & License Types)
* `adb4f930` fix(ecc): Script to cleanup ECC information in release
* `d0ead7d1` fix(rest): Added component type tag in release api
* `f0f308e4` upd(maven): Update maven build infra
* `2db4244f` fix(UI): Do not copy specific external id while cloning release
* `b8190e25` fix(UI): Disable write access from UI
* `9f5e1ddd` fix(CrUi): fix the critical CR creation issue
* `a6f8fa65` fix(ProjectUI): fixed Release filter bug in AttachmentUsage tab
* `77e0ec1d` fix(ui): Generate portlet X url inside portlet Y
* `33908857` fix(report): Nullpointer downloading report
* `e1dd21fc` fix(jenkins): Update old eclipse jarsigner
* `f35c6244` fix(deps): Fixed wrong dependency download
* `7ba948c4` fix(docker): Fix double called shutdown script
* `d2d8011f` bug(docker): Fix invalid commited docker props
* `9cddc708` upd(Docker): Upgrade docker and versions for new Liferay
* `3a0d8c38` fix(AdminUI): Prevent license type duplication with case insensitive check
* `17a82169` fix(ui): cannot link Component with closed project
* `6d0a20ef` fix(REST): fixed release update issue for releases with invalid licenses

### Infrastructure
* `a2b75597` fix(doc) : update migration Readme
* `b7048928` upd(README): Update with new information
* `e130c068` chore(deps): bump spring-security-core in /frontend/sw360-portlet
* `6b8c6e7d` Update githubactions.yml
* `8602a169` WIP
* `e7e9858f` chores(liferay): updated liferay kernel and theme
* `9e64374c` chores(upgrade): Updated default country Id of liferay
* `f19f0203` chores(upgrade): Fixed the ui issues
* `71145b2a` chores(upgrade): Updated default country Id of liferay
* `a7fd29d7` chores(upgrade): Fixed the ui issues
* `822597c2` Updated versions in bnd file according to Liferay 7.4.3.18 GA18
* `9efff9ff` chores(upgrade): Upgrade Liferay to 7.4.3.18 GA18
* `32bc4839` chore(rel): Changing back to 16.1.0-SNAPSHOT

## sw360-16.0.0-M1
This tag covers many corrections/bug fixes after the 15.0 release.

This release provides features, muliple bug fixes for release 15.0, for example, new REST endpoints, new integration test suite.

### Migrations

For existing installations, a data migration is required. Please go to the readme file in scripts/migrations to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the DRYRUN variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
Abdul Kapti <abdul.kapti@siemens-healthineers.com>
Alberto Pianon <alberto@pianon.eu>
Anupam Ghosh <anupam.ghosh@siemens.com>
dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
Helio Chissini de Castro <helio.chissini-de-castro@bmw.de>
hoangnt2 <hoang2.nguyenthai@toshiba.co.jp>
Jaideep Palit <jaideep.palit@siemens.com>
Kouki Hama <kouki1.hama@toshiba.co.jp>
Pham Van Hieu <hieu1.phamvan@toshiba.co.jp>
Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
Tran Vu Quan <quan1.tranvu@toshiba.co.jp>
tuan99123 <tuan2.nguyennhu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features
* `1f6db6db` upd(mockito): Update the deprecated old mockito-all to mockito-core
* `29d019b6` feat(ui): Ability to filter for active users
* `0d0de03c` feat(ReleaseUi):Display AssessmentSummary info from CLi in Release details page
* `709a5ec9` feat(UI): ModifiedOn & MOdifiedBy fields for Project/COmponent/Release
* `73fe7e68` feat(export): Enable mailing for exported spreadsheet for components
* `bbc37a93` feat(ProjectUI): added filter for linked release/projects table
* `a9053df2` feat(ProjectUI): AttachmentUsages - Added option to filter for releases without source attachments
* `f7aebb1e` feat(rest): Add upload description to trigger fossology process
* `26226fbb` feat(exportExcel): Send an email to user with download link once export completed
* `860e420d` feat(exportExcel): Generate and save excel to file system, Download generated file with token
* `07b54e93` feat(UI): Display Licenses from Scanner findings in ISR attachments
* `9511adb7` feat(obligation): add function Edit/Duplicate/Changelog for Obligation
* `830f463a` feat(ui) : Strengthen sw360 admin privileges about Read and Write
* `7dd31343` feat(compose): Common network adn Fossology decoupling
* `5974152f` feat(ProjectUI): Disabled CR based on project Group
* `0f2e4c14` feat(rest): Get Project Vulnerability by external id and release id
* `3dfe2bbc` feat(projectUi): Update some fields in a Project in closed state
* `440a6fda` feat(docker): Overhaul SW360 docker
* `0dc962d0` feat(script): Addition to update project field starting with some value
* `e5516c21` feature(docker): Run sw360 as non-priv user
* `cec73056` feature(docker): Use volumes with tomcat
* `33481c32` feature(docker): Add fossology on the mix
* `4036a822` feat(project): Added  vendor for project

### Corrections
* `00271e79` Fix (Component): Fix bug component list sorting
* `3eb27362` fix(closedproject): Fixed issue w.r.t. editing close project
* `8911a4c4` fix(project): Added write permissions for closed project
* `1bef35d3` update(ghactions): Improve gh actions process
* `bcdfad6b` update(docker): Docker to use latest Ubuntu LTS
* `728acb20` fix(export): Added missing ECC AL column and release vendor in project export
* `8efc4871` fix(rest): Added release main licenses in the response
* `5f5bca8a` fix(ISR):Fixed source file not found in ISR & Total files count mismatch
* `b4f0b870` Fix (Release): Fixed vulnerability can't be deleted when it is linked with a deleted release
* `f8052466` fix(UI): fix Some long sentence can't show property in License Obligation
* `8ead75c3` fix(ui): Display url, email, text  of Additional Data for Component and Release
* `bafd477f` fix(CR-UI): fixed the count mismatch in Open Components column of CR table
* `e776a969` fix(excel-export): fixed project filter issue while exporting excel
* `bcc2d89c` fix(Obligation): Save Admin Level Obligation based on Obligation topic
* `1bec6af2` fix bug Invalid GitHub action #1519
* `9bc9b9bb` Fix(License): Fix bug one license cound add only 10 obligations
* `4b7197b4` Fix(REST): fix visibility of Project Rest API
* `aef08989` fix(docker): Add better proxy documentation to docker-compose
* `534ee6f7` fix(ui): Fixed Obligation count in project view
* `cac1b13e` fix(thrift): Updated thrift configuration to adopt configurable max message size and max framesize
* `2fab647b` typo in the docker run command
* `8d1ddfc3` fix(compoent-visibility): Moderation request for clearing admin
* `d92ecace` fix(ui) : modify translation for search function
* `3792db20` fix(ModerationRequestUI): Fixed project Moderation Request UI is not loading
* `1c0dd050` fix(Dockerfile): Make Dockerfile more consistent
* `a8c2334e` fix(merge): Optimized code to check for write permission of release and components before starting to merge
* `9bbb49ba` fix(modReq): Fixed moderation request for release with version overwrite
* `d1fd4307` fix(ReleaseClearingState): ClearingState not changing to New from Scan Available
* `cbec94a4` fix(api): Correct the ECC status when release is created by API
* `f0f9ff62` fix(docker): Added missing license
* `6fb1f415` fix(docker): Add Document Library as volume to enable keep custom settings
* `fde1f460` fix(docker): Add proper missing clucene config
* `b719f989` fix(docker): Add better proxy handling
* `11e24172` fix(docker): Get liferay from github releases
* `6bddc2bf` fix(docker): Reduce first bootstrapping
* `5df8eb4a` fix(docker): Update README_DOCKER.md
* `0e917987` fix(docker): Update documentation with CSS issue
* `e1a21e07` fix(docker): Update documentation with CSS issue
* `cfe7e413` fix(docker): Improve documentation and persist porta-ext.properties
* `e335c374` fix(docker): README update and cert ignore for curl
* `ab23d0cc` fix(docker): Thrift builds now under tmpfs
* `ff9409fd` fix(docker): Improve build speed and build layers size
* `5467abf9` Update docker base using Eclipse Temurin
* `681eb0c4` fix(ui): Restrict visibility of each component/release like Project
* `0b06f3ee` fix(ui): Fixed pagination of component list with search params
* `f14298a4` Fix search function with key is empty

### Infrastructure
* `7332bec0` chore(dependencies): spring vulnerbility - cve-2022-22970,cve-2022-22971
* `3efa3a56` (chores): updated README.md and download_dependencies.sh files
* `7541ec8d` chore(deps): bump spring-security-core in /frontend/sw360-portlet
* `a17efda8` chore(deps): bump gson from 2.8.6 to 2.8.9
* `18763b51` chore(deps): bump jackson-databind from 2.11.3 to 2.12.6.1
* `2502b58d` (chores): fix security vulnerabilities
* `ce57d9b5` Update information about port redirection
* `ea798093` Update README_DOCKER with typos fixing
* `a7a75336` chore(rel): Changing back to 15.1.0-SNAPSHOT

## sw360-15.0.0-M1

This tag covers many corrections/bug fixes after the 14.0 release.

This release provides features, muliple bug fixes for release 14.0, for example, new REST endpoints, new integration test suite.

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
Anupam Ghosh <anupam.ghosh@siemens.com>
dependabot[bot] <49699333+dependabot[bot]@users.noreply.github.com>
Gaurav Mishra <gmishx@gmail.com>
He, Albert <albert.he@sap.com>
Jaideep Palit <jaideep.palit@siemens.com>
ravi110336 <kumar.ravindra@siemens.com>
Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features

* `9807d381` feat(ui): Added new Clearing State and Attachment Type
* `77f06a6e` feat(ci): Remove dependency of commonsIO from client
* `be212373` feat(ci): Fixed Attachment test cases
* `bf43f889` feat(ci): Fixed Release test cases
* `790c935f` feat(ci): Fixed component test cases
* `32ae085f` feat(ci): Run Client Integration Test for rest api on DB
* `77f49ec2` feat(ui): Added new column for ECCN in ECC status tab of project details view
* `8ed3c68d` feat(AttachmentTypeUI):Add a new attachment type Security Assessment.
* `2e593adf` feat(client): Added Java Client Apis for vulnerability endpoints.

### Corrections

* `2b562699` fix(ci): Fixed vulnerability IT testcases
* `854c6453` fix(release): Fixed mainline state is empty when creating a release by ui or rest
* `be26f6ca` fix(ci): Fixed Project Client Testcases
* `e06eb192` fix(ci): Fixed License Testcases
* `2261b62f` fix(script): Fixed deployment status check after spring boot updat
* `02ecfe6f` Fix default config not working issue
* `30e404bd` Fix component list sorting error
* `f6337094` fix(rest): Optimize rest api for get project by tag, type, group

### Infrastructure

* `376d5b94` chore(deps): bump log4j-core from 2.17.0 to 2.17.1
* `4fc46d41` chore(deps): bump log4j-core from 2.16.0 to 2.17.0
* `c386b4c6` log4j version upgrade to 2.16.0(log4j-vulnerability)
* `b8ebd682` chore(rel): Changing back to 14.1.0-SNAPSHOT
* `0368ae99` chore(readme): Update release badge to latest


## sw360-14.0.0-M1

This tag covers many corrections/bug fixes after the 13.4 release.

This release provides features, muliple bug fixes for release 13.4, for example, new REST endpoints, new functions in the UI and changelog enable/disable from sw360.properties.

### Migrations

For existing installations, a data migration is required. Please go to the readme file in scripts/migrations to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the DRYRUN variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
Abdul Kapti <abdul.kapti@siemens-healthineers.com>
Anupam Ghosh <anupam.ghosh@siemens.com>
Jaideep Palit <jaideep.palit@siemens.com>
Kouki Hama <kouki1.hama@toshiba.co.jp>
Michael C. Jaeger <michael.c.jaeger@siemens.com>
ravi110336 <kumar.ravindra@siemens.com>
Shi Qiu <shi1.qiu@toshiba.co.jp>
Smruti Prakash Sahoo <smruti.sahoo@siemens.com>
Tran Vu Quan <quan1.tranvu@toshiba.co.jp>
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features

* `e1923ac3` feat(UI): import OSADL obligation information and update screen of Adding new obligation
* `2b6b9a9d` feat(UI): CLI file clean up assistant
* `3702de56` feat(rest): Added rest api to create duplicate of project
* `8ff2748f` feat(RestAPI):Update the attachment status with the approver/rejecter Name and Group.
* `e3d8122a` feat(ProjectUI): Add new values to Obligation status
* `3bab5e99` feat(ui): Display,update vulnerability for linked projects in project details view
* `8d1f96ff` feat(log): Added output processing of the change log
* `a873ad83` feat(ReleaseUI): License to SourceFile Mapping
* `533ace69` feat(rest): Add Rest API for linking release to release

### Corrections

* `ea72ce63` fix(ui): Fixed redirect page from Release Edit page to Release Details page
* `ce9d9550` fix(changelog):Fixed the file permission issue for sw360 changelog.
* `9ef38314` fix(rest): Change base url of health api from /actuator to /
* `843f1f8d` fix(rest): Get component by name case insensitive
* `96a59335` fix(rest): Create duplicate project clearing state should always be open and not copied
* `fc1f1e39` fix(sw360ChangeLog):Configure the sw360ChangeLog path.
* `d27527d3` fix(docker): Fixed cannot upload attachment more than 1 MB by Rest Api
* `46e6eb18` fix(views): Optimize views for components
* `2e8a9cc8` fix(views): Optimize views for releases
* `21682a3a` fix(views): Optimize views to load large projects
* `65719867` fix(rest): Fixed hateoas link not showing correct protocol
* `0ed91d75` fix(ui): Links in ReadmeOss as HTMl are not rendered properly
* `edeb13d2` fix(ui): fix the bug that attachments usages in project cannot show other line
* `5bff785f` fix(rest): Update project vulnerabilities
* `0202f9df` fix(rest): Fixed projects loading issue in REST
* `62d8887b` fix(UI):Component details not shown for the Security Admin Role.
* `1db9afda` fix(rest): Added new parameter luceneSearch to Get Project List Api, to get project list based on lucene search
* `3305fc6b` fix(Japanese) : Update and modify Japanese translations
* `2f85cf70` fix(projects): Fixed thrift timeout by optimizing projects loading
* `aa8574eb` fix(upgradeVersion): Updated resource server properties for Spring 2.X
* `a0f1861b` fix(upgrade version): fixed the test cases failure issue when generating the rest docs.
* `033d912a` fix(upgradeVersion): Fixed Test case for authorization server with spring boot version upgrade   * Refactored code and removed commented lines
* `71bf74bc` fix(upgradeVersion):Upgrade version.
* `2e98d07d` fix(RestAPI):500 Internal server error from releases API.
* `eb6192bc` fix(ui): Cleanup moderation request on deleting project/release/component
* `57e08173` fix(ui): Changes in External urls in Project are not registered in Moderation Request. Closed Moderation Request doesnot show Proposed changes
* `8b5ffecc` fix(Rest):make SW360 REST API Get Releases by Name Case-Insensitive.
* `97a72951` fix(DBTestsFail): Migrating databasetest.properties to couchdb-test.properties.
* `6c3c51ec` fix(log): Fix indentation issue in source code.
* `4ab50904` fix(MyProjectErrorMessage):update the error message in UI for the project which is not accessible.
* `d2f22b80` fix(ui): Fixed js error while  merge component/release with null additional data
* `9c4d2f0d` fix(rest): Added exception processing for authorization
* `af443442` fix(script): add password and user in couchdb-lucene.ini
* `318d0923` fix(docker):Update couchdb3.1 ubuntu20.04 liferay7.3.4 postgresql12
* `5ec1df6a` fix(ci) added new files to license check script
* `26dc7333` fix(ui): Fixed create/update users with uppercase email or externalid
* `db1c1a97` fix(ui): User should be able to edit group of project


## sw360-13.4.0-M1

This tag covers many corrections and bug fixes after the 13.3 release. Th eproductive use of 13.3 has revealed a number of issues resulting from the big persistence layer switch.

This release provides also features, however, some smaller news are there, for example, new REST endpoints or new functions in the UI.

### Migrations

For this version, no database migration is necessary.

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
abdul.kapti@siemens-healthineers.com
jaideep.palit@siemens.com
kumar.ravindra@siemens.com
michael.c.jaeger@siemens.com
nam1.nguyenphuong@toshiba.co.jp
smruti.sahoo@siemens.com
yosuke.yamada.no@hitachi.com
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Features

* `3089008c` feat(rest): Support map of release id to usage as request body in addition to previous array of release id for
* `df2f6dad` feat(VirusScanSchedulerService): Scheduler Service for deletion of attachment from local FS
* `276650a9` feat(ObligationHelpTextforProject): Provide the different obligation help text from the Projects Screen
* `ec37c480` feat(moderations): Pagination in requests tab for moderations
* `0d739556` feat(obligationlevelhelptext):Provide info text for different obligation Level
* `83282112` feat(ProjectUI): feature to add License Info to linked releases from License Clearing tab
* `afdac6f5` feat(ProjectVersion): Added the project version in the search Project filter
* `4b1a1b3f` feat(ProjectUI): Fixed copy of projects removes linked subprojects
* `d44b63ba` feat(ProjectGroupFilter):Filter the projects in Advanced Search based on Projects Group
* `4140a8ad` feat(rest): Added new endpoints to update attachment info of Project, Component, Release
* `96443359` feat(rest): Added rest endpoint to update project-release-relationship information of linked releases in a project
* `756190b4` feat(ProjectUI): feature to display the source files linked with the licenses

### Corrections

* `ef27ad5d` fix(rest): Auto-set release clearing state
* `debfe70d` Fix: Rest interface can not handle licenses which do not exist in the database #534
* `2d56d0b4` fix: Wrong error handling when deleting multiple components #851 nam1.nguyenphuong@toshiba.co.jp
* `9a31049d` fix(script): Build failure of sw360dev.Dockerfile and compileWithDocker.sh
* `9f32b882` fix(readmeossdownload): Null pointer while downloading readme_oss
* `f0aa5cbf` fix(ui/rest): Issue fetching releases by external ids and null value in external id breaks the release view
* `baaa9f42` fix(search): search releases while linking to project
* `00083ea8` fix(backend): Issues with boolean and timestamp field deserialization and get attachment info REST


## sw360-13.3.0-M1

This tag is applied to have the migration from cloudant to ektorp in one single step. Ektorp is a Java library which provides an object oriented interface to the (REST-based) access to couchdb. It has been used in sw360 from day 1. Now we concluded to replace ektorp: it does not support paging; having our server growing larger and lager and serving more and more users, receiving results sets from a couchdb view without paging is a pain. And it did not look like it will be supported, because the ektorp project looks calm now (last commit to master in 2017). Among the available options for replacing ektorp, we choose the java-client from the open source project cloudant (version 2.19.1, see https://github.com/cloudant/java-cloudant). It supports paging and offers potentially other interesting features (caching, compatibility with MongoDB, etc.).

### Migrations

For this version, no database migration is necessary.

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
smruti.sahoo@siemens.com
```

Please note that also many other persons usually contribute to the project with reviews, testing, documentations, conversations or presentations.

### Infrastructure

* `0e22d55e` feat(components-pagination): paginated view response for components
* `fd95a2cf` feat(cloudant): Migrating from ektorp to cloudant java client

## sw360-13.2.0-M1

The reason for this tag is to have the last release before the ektorp framework to the new cloudant framework for access to the couchdb. This upcoming change will touch a large number of places in the code and thus a last release before this larger change will be merged.

As per notable feature there is the new UI in the admin area to issue the OAuth client credentials for the OAuth legacy workflow for the REST API. Another feature is the storing of all attachments (at upload) also to a configurable location in the file system. This helps anti virus software to scan these instead of requesting them from the couchdb. Note that files are stored at the configured path with `user_mail/document_id` folder structure to quickly track down origin of viruses and malware.

This milestone tag also chovers changes to the build infrastructure on the eclipse servers to prepare future releases.

### Migrations

For this version, no database migration is necessary.

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
abdul.kapti@siemens-healthineers.com
jaideep.palit@siemens.com
kumar.ravindra@siemens.com
kouki1.hama@toshiba.co.jp
lars.geyer-blaumeiser@bosch.io
michael.c.jaeger@siemens.com
smruti.sahoo@siemens.com
```

### Features Summary

* `d8021733` feat(AttachmentVirusScan): Store attachment to File System asynchronously, handle saving of large multi-part attachments. Fix test cases
* `5c77743f` feat(AttachmentVirusScan):Store the attachment to local file system for virus scan.
* `d97146a3` feat(REST): Added new Rest API endpoint for reading clearing request
* `50f576a2` feat(OAuthClient): Create, update, delete OAuthClient from UI
* `d4017345` feat(PredefinedTags):Predefined tags per group in the Projects Tag field.
* `0c7fc59a` feat(UI): added button for copying document id to clipboard

### Corrections

* `d19d08d0` fix(rest): Added support for pagination and retrival using multi value `projectRelevance` param
* `3419b4a6` fix(search): Removing support for `_fti` hook based lucene search for couchdb 1.x
* `f783240a` fix(rest): Fix status code when moderation request is created as a part of an API call
* `4f2c2121` fix(moderaion):add CommonUtils.addAll(moderators, dbcomponent.getModerators());
* `8b867c19` fix(build): Fix issue with overwriting of patchlevel variable in pom.xml
* `b9a38744` fix(test): Use test databases in maven test phase
* `c68b4d4a` fix(OrtIntegration): Fix client to perform case insensitive search of component.
* `784fbafc` fix(script): Utility script to recompute clearing state of release
* `ce69b3bd` bug(eclipse): Quickfix for maven flatten pom problem

### Infrastructure, Docs and Refactorings

* `958a8a77` chore(tag) changing back pom.xml shapshot version tag

## sw360-13.1.0-M1

This time: client libraries. This release among other things brings the client libraries taken over from the sw360antenna project and moved them into the sw360 code base. The client libraries enable Java applications to communicate with a sw360 server via REST calls. Other notable contributions include:

* Support for CouchDB 3.x
* Massive speedup of SPDX import by switching to streaming based parsing for license information for large files
* Single container setup (see `Dockerfile` in project root) for super easy deployment of sw360
* More UI improvement on sorting and filtering in list views
* Supporting multiple templates for the project clearing reports
* REST: Manage used attachments for license info generation and better querying of vulnerabilities

### Migrations

For this version, no database migration is necessary.

### Credits

The following github users have contributed to the source code since the last release (in alphabetical order):

```
abdul.kapti@siemens-healthineers.com
jaideep.palit@siemens.com
kumar.ravindra@siemens.com
kouki1.hama@toshiba.co.jp
lars.geyer-blaumeiser@bosch.io
michael.c.jaeger@siemens.com
smruti.sahoo@siemens.com
Stephanie.Neubauer@bosch.io
```

### Features Summary

* `0b7818de` feat(MyProjectsUI):Add additional filter to MY PROJECTS homepage based on clearing state
* `9e98dd3f` feat(ChangeLog): Highlight changes between old and new revision of Document
* `eef05a1b` feat(ProjectUI): Sort & Filter for ClearingStatus TreeView table
* `b6cd9df7` feat(Issue Template):Update issue templates for bug and feature
* `fb15708c` feat(ui):Rename and Re-arrange the Tabs under Projects section
* `98aa0859` feat(ProjectUI): Release Filter based on attachment availability
* `29308987` feat(clearingreport): Feature to select template for Project Clearing report
* `fc024b45` feat(ReleaseUi): Add other / detected license in release
* `04139347` feat(ui-rest): Provide option in attachment usage to include/exclude concluded licenses during LicenseInfo Generation
* `1f995bfa` feat(rest): Filter for get project vulnerabilities endpoint
* `1d771d30` feat(rest): Added endpoint to get changel og by document id
* `68ce3cf8` feat(ui): Display Id in summary page of project, component and release
* `5f2a4089` feat(http-support): add http support library for sw360
* `502d9087` feat(sw360Docker): Single container Docker for SW360
* `948924f0` client(test): add failsafe plugin

### Corrections

* `7091c4b6` fix(spdxtools):Use toArray(new Node[0]) for shorter code and better performance
* `8b4ebc00` fix(version): Increase minor version to ensure proper version sequence
* `31909cce` fix(pom): Fix indentation of profile
* `eefcf17f` fix(excelexport): Projects with linked releases excel export error
* `2ed2ad80` fix(LicenseInfo): Optimized loading of license info, source code download, Clearing report page
* `034f291c` fix(mergeComponentRelease): Attachments not linked properly from source component/Release
* `c3830559` fix(spdx): import large spdx rdf files
* `b08d2f44` fix(datahandler): Modified ektorp queryView call to support CouchDB 3
* `d9756e6a` fix(Rest): Create/Update Release with name same as component name

### Infrastructure, Docs and Refactorings

* `306c2080` chore(eclipse): Change Jenkinsfile to run release or commit count builds
* `948c7bac` chore(eclipse): Build on eclipse ci for deployment of java artifacts
* `ba666266` refactor(client): missing license headers
* `867372bd` refactor(http): Change http mockito to same version
* `ba72cb7d` test(client): fix mockito dependency
* `cfa8d512` refactor(pom): move version of purl to parent pom
* `31a239eb` doc(client): add documentation of the sw360 data model
* `cd3ac486` doc(http-support): Add site to http support
* `4670fffe` refactor(client): Remove all antenna mentions
* `b89e04ce` refactor(client): remove antenna http support and switch to sw360
* `834c1c79` refactor(client): Refactor package name
* `7a6f295c` refactor(client): Add dependencies to poms

## sw360-13.0.0-M1

We tagged this release, because there are persons testing the current master and not seeing the migration script on the database required. The migration on the database came in because of changes on the obligations. After the major work on the obligations data model in the previous release, more work on the UI made a migration script necessary (number `042`). Please note that per our versioning convention, the database migration script makes the tag `13.0` not `12.1`.

### Migrations

For existing installations, a data migration is required. Please go to the readme file in `scripts/migrations` to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the `DRYRUN` variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in reverse order of commit appearance):

```
smruti.sahoo@siemens.com
jaideep.palit@siemens.com
abdul.mannankapti@siemens-healthineers.com
michael.c.jaeger@siemens.com
external.Martin.Idel@bosch.io
```

### Features Summary

* `1246c023` feat(SplitComponent): Add tooltip for releases of component with SourceCodeDownloadUrl and BinaryDownloadUrl during split feature
* `2eafe3d5` feat(rest): Accept 'downloadurl' in request body as 'sourceCodeDownloadurl' as an alternative to original value 'sourceCodeDownloadurl' for Create and update Release APIs
* `ccf05247` feat(ChangeLogs): Fixed issue related to null to empty string or collection conversion
* `20be42db` fix(rest): Fixed update Project API issue - unexpected changes in some fields like moderators, contributors, etc
* `cf4bdcfa` feat(UtilityScript): Script for couchdb 2.x to update a field(String) in project document to a new value
* `ea009aed` feat(Obligation): Add License Obligation from License Database based on licenses found in accepted attachments in Release and its LicenseInfo attachmentUsage in Project
* `a6cf31a3` feat(projectEdit): Project creators and moderators can edit few fields in a closed project
* `2496f037` feat(ClearingReport): Added hyperlink to release document in project clearing report, Changed Font Style (Arial) and Font Size (9) for table content
* `bd07d53e` feat(CR-UI): Added Advaced filter for CR & fix # of components count

### Corrections

* `c18b42b9` fix(clearingreport): Error while downloading clearing report
* `3ff60a09` fix(ExportSpreadSheet): Fixed ClassNotFoundException while export Spreadsheet
* `431e1673` fix(ClearingReport): Fixed null pointer issue for replace text in Clearing report
* `3ff60a09` fix(ExportSpreadSheet): Fixed ClassNotFoundException while export Spreadsheet
* `431e1673` fix(ClearingReport): Fixed null pointer issue for replace text in Clearing report

### Infrastructure

* `71348b4f` chore(deps): Upgrade dependencies (LibreOffice et al)

## sw360-12.0.0-M1

This release something special because it brings a lot, really a lot of changes in the database model, more specifically it is a refactoring of the licenses and obligation objects. Following corrections:

* Risks are dropped and migrated to obligations
* Term "todo" is eliminated and we aim at consistently use "obligation"

Then there are two new dimensions of obligations, first obligation level

* Organisation obligations: obligations that apply for all projects of the sw360 instance.
* Project obligations: obligations that apply for a specific project, for example, obligations need to be applied to software which is delivered on a device without display.
* Component obligations: obligations that apply to a release to be more precise, for example IP issues coming when using a particular release.
* License obligations: obligations which come from using software under a license.

Second, the obligations have types:

* Permissions
* Restrictions
* Obligations (finally)
* Risks (for example patent litigation clauses)
* Exceptions (for example classpath exception with GPL)

So that involves a lot of changes to the data model, and resulting a lot of migrations. We apologize in advance for the 18 migrations scripts to execute. But it will be easier to have individual migration scripts for particular changes instead of having a large one. Please refer to scripts/migrations/README.md for further details. Please note that in general, all scripts have a `DRYRUN` variable which is set to `True` by default and needs to be set to `False` to apply actually changes to the database.

Besides, this release has also some other changes, including:

* changing download URL into two attributes: binary download URL and source code download URL
* New REST Endpoint: Search!
* if you ant to write clients using REST: Pagination for some of the major listings!

### Migrations

For existing installations, a data migration is required. Please go to the readme file in `scripts/migrations` to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package. Please note that you will need to change manually in the python file: the `DRYRUN` variable and the couchdb URL (if that is not on localhost or requires password or both).

### Credits

The following github users have contributed to the source code since the last release (in order of appearance):

```
<abdul.mannankapti@siemens.com>
github dependabot ;-)
<jaideep.palit@siemens.com>
<michael.c.jaeger@siemens.com>
<smruti.sahoo@siemens.com>
<Stephanie.Neubauer@bosch.io>
```

### Features Summary

* `596ed7bb` feat(ProjectListUI): Added clearing state filter in Project List
* `693dc596` feat(rest): New search resource endpoint and get releases for multiple projects
* `a2577cf0` feat(rest/ui): Project vulnerability enpoint update & added new projectrating in UI
* `c1b1e33b` feat(ui-rest): Changes in Release information, change title "Download URL" to "Source Code Download URL", add new data filed "Binary Download URL", added new field in excel sheet
* `99b3f816` feat(ProjectTodo): Remove ProjectTodo and UI changes for Obligation and ProjectTodo
* `7b9b73a7` feat(projecttodo): Migration Scripts
* `cb890218` feat(ProjectTodo): Renamed type to obligationType ,Changed required licenseIds to optional, Added optional ObligationLevel obligationLevel in ObligationStatusInfo
* `04020bef` feat(CR-UI): Enhancement & Bug fixes
* `1d6d2b32` feat(licensemodel): Drop Risk and Risk category and merge it with Obligation
* `3ac3ba23` feat(ProjectObligation): Changes in Project Obligation Data Model, renamed linkedObligations to linkedObligationStatus in ProjectObligation struct, renamed struct ProjectObligation to struct ObligationList
* `c009f2c8` feat(obligation): Rename product obligation to project obligation
* `fcfec496` feat(LicenseDataModel): Merge LiceneObligation with Obligation
* `c5e4e1e6` feat(ui): Allow access to merge/split of component and release based on user role configured in properties (6 weeks ago) <jaideep.palit@siemens.com>
* `af625d7b` feat(ProjectUI): Added 2 new fields in Project Obligation
* `5b837649` feat(Project-UI): Added new field in Advanced Search for Projets
* `ff4a9af4` feat(LicenseInfoObligation): Rename Obligation in LicenseInfo.thrift to ObligationAtProject, added null check in change log for merge release
* `6c13cc93` feat(ObligationDataModel): Changes in Obligation data model, Renamed struct Obligations to struct Obligation in License.thrift, Renamed existing obligationType to obligationLevel, Created new obligationType field which has Permission,Risk,Exception,Restriction as options, Fixed adding obligation in licenses tab
* `067b731f` feat(rest): Adding pagination while listing projects and listing project releases

### Corections

* `a2dd35de` fix(lucene): fix parameter allow leading wildcard to true
* `9ac6e93e` fix(ModerationRequest): Fixed Moderation Request not opening when associated attachment deleted
* `51ab6e0b` fix(ProjectListUI): Fixed sorting of project clearing state in Project List page
* `0d525531` fix(Report): Fixed Clearing report to show project, component, organisation obligation
* `92d00ab1` fix(Obligation): Expand/Collapse all columns including comment using single leftmost toggle button for a row, Remove truncate for Obligation Text, Added expand collapse column feature for comments
* `5a1422e6` fix(obligations):cover null pointer case if file with obligations is missing
* `51860a0f` fix(moderation): Project moderation fix
* `2f9a6879` fix(UserSearch): Fixed search user functionality

### Infrastructure

* `d04911b8` chore(deps-dev): Bump junit in /backend/src/src-attachments
* `4a3e8904` chore(deps-dev): Bump junit in /backend/src/src-licenseinfo
* `4f3c3ea8` chore(deps): Bump junit from 4.12 to 4.13.1
* `ca348628` typo(rest): fix patchComponent in releasecontroller is patchRelease

## sw360-11.0.0-M1

The changes for this release incorporate a larger jump from the previous release, because it changes the sw360 infrastructure to the following versions:

* From Couchdb 1.X to Couchdb 2.X and Couchdb Lucene 2.1
* From Java 8 to Java 11 - tested with the OpenJDK
* From Liferay Community Edition 7.2.1 to 7.3.3
* From thrift 0.11 to 0.13

Accordingly, also the vagrant project has changed: the current latest master of sw360/sw360vagrant builds with Java-11-based versions of sw360 (onwards from commit `0269392` at https://github.com/sw360/sw360vagrant).

Apart from the changes to the infrastructure, a number of nice new features are introduced, including:

* A Japanese language file for SW360
* Multiple values for external ids for the same keys
* A completely new health check service for better monitoring of an sw360 installation
* Improvements on project handling

For corrections and further changes on the infrastructure, please refer to the listed commits below.

### Migrations

For existing installations, a data migration is required. Please go to the readme file in `scripts/migrations` to see more information:

https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md

For running the migrations scripts, you will need python and the couchdb package.

### Credits

The following users have contributed to the source code since the last release (in order of appearance):

```
albert.he@sap.com
smruti.sahoo@siemens.com
michael.c.jaeger@siemens.com
kouki1.hama@toshiba.co.jp
oliver.heger@bosch.io
Stephanie.Neubauer@bosch.io
jaideep.palit@siemens.com
kouki1.hama@toshiba.co.jp
nam1.nguyenphuong@toshiba.co.jp
abdul.mannankapti@siemens.com
```

And many thanks to all the other contributions in presentation, issues, discussions!

### Features

* `60f82182` feat(ProjectReleaseRelation): Added new Field comment, createdOn, createdBy in ProjectReleaseRelation
* `c4342f38` feat(ui): Added link to project button from project detail view
* `137b46a7` feat(language): add Japanese properties
* `4d4184d3` feat(ProjectUI):Added Expand/Collapse All and Search in AttachmentUsageTable
* `1b4f2362` feat(project-report): Layout and content update in project report
* `1ee05b59` feat(ComponentUI): Added new filters in Advance search
* `30ce4db1` feat(ExternalIds): Change file permission
* `2442e1f2` feat(ExternalIds): Change file permission and fix typo of special character
* `753d3889` feat(ExternalIds): Add comments to Component, Release and Project rest APIs
* `0049dd3b` feat(ExternalIds): Add byExternalIds views migration scripts, and upgrade to new version 11.0.0-SNAPSHOT
* `bb2f2950` feat(ExternalIds): 1. Handle EscapeXml for external id value, 2. Fix "Upon update of existing project or Component or Release without any change in External IDs"
* `6ec67338` feat(REST): Whitelisting field in REST API response
* `5ee02f75` feat(EditProjectUI): Release table in edit project page should be sorted and omit vendor name
* `c0bf7132` feat(CRView): Clearing Request Comments enhancements

### Corrections

* `73894c08` fix(resource-server): Resolve logback conflict
* `40f4a3aa` fix(ui): Prevent resubmission of form for Project, Component, Vendor, Moderation inorder to prevent loss of data.
* `6b484677` fix(ui): Fixed download license disclosure error upon selection of corrupted attachment
* `b8446dc1` fix(license): Fixed the NullPointerException and addressed code duplication
* `a92d2677` fix(byExternalIdView): Fixed the byExternalIds view not working if the value is number
* `f62a685f` fix(Language_ja): change datatables.lang's URL
* `d65be244` fix(ImportSPDXBOM): Set Default value[Default_Category] to categories field of Component if found null or empty
* `fda56f18` Fix: 'Download license archive' button in Admin>'import & Export' page is not working #906
* `56eb7074` Fix: import spdx information #927 #915 and change quotes
* `538b1aa7` fix(license): Fixed the license loading issue

### Infrastructure

* `c0685187` chore(script): Added support to uninstall the current thrift version
* `14b1a4af` chore(deps): Bump jackson-databind in /backend/src/src-fossology
* `4f7234cc` chore(java): Support for Liferay 7.3.3 GA4
* `d4c6983c` chore(java): Fixed Deployment issues
* `5d484ee1` chore(java): Updated Spring version
* `d247a0ff` chore(java): updating test deps for java 11
* `3a5958b6` chore(java): migrating to openjdk java version 11
* `c5f82e0e` chore(logging): Added a library containing the log4j2 classes
* `aa6d5ae0` chore(logging): Fixed test failures caused by NoClassDefFound errors
* `fe659050` chore(logging): Updated OSGi package imports
* `68b91bcc` chore(logging): More tweaks of logging dependencies
* `e4060da6` chore(logging): Switched logging configuration to log4j2 format
* `ebc8f852` chore(logging): Upgraded from log4j 1 to log4j 2
* `7866a852` chore(logging): Removed unused dependency to logback
* `465fc5fa` chore(couchdb): Support CouchDb Lucene 2.1.0 with CouchDb 2.1.2 and backward compatibility
* `bbabafd7` chore(Portlet): Rename Moderation portlet to Requests
* `f512b867` chore(changelog): fixing formatting
* `a6d07505` chore(release): changing pom file for 10.0.0-SNAPSHOT


## sw360-10.0.0-M1

Again, another data model change, new major version. Please see the script `018_remove_unwanted_field_from_clearing_request.py` in the directory `scripts/migrations` to change the data model accordingly. The script is necessary for existing clearing request records; not executing the script will lead to malfunction of the sw360 application.

The update improves also runtime stability, because the escaping when displaying quotes has been improved: previously, special characters such as quotes have compromised the rendering of the page. Now, the content is rendered in a correct way.

Further improvements include:

* The ability to split releases from a component and assign this release to another component. This is the opposite case of merging components. On one hand it can undo mistaken component merges. On the other hand, user input, creating a release at the wrong component, can be corrected now.
* a new REST endpoint to request all details from a larger list in one REST call.
* a new REST endpoint to delete attachments from the REST API

More features include the ability to search for IDs when linking releases to projects or enhancements to the clearing request structures.

### Features

* `ef6170e1` feat(attachments): Evaluate check status before deletion.
* `ea6d31ad` feat(CRUI): Modifications in Clearing Request table in moderation tab.
* `90dbdb52` feat(attachments): Updated REST documentation.
* `220f991f` feat(attachments): ComponentController can now delete attachments.
* `5f504aef` feat(attachments): ReleaseController now supports deleting attachments.
* `2930cea5` feat(attachments): Added function to prepare deleting attachments.
* `8adb9147` feat(attachments): Implemented ThriftAttachmentServiceProvider.
* `daa3b3fb` feat(attachments): Introduced ThriftServiceProvider interface.
* `5783cc3b` feat(rest): Whitelisting project 'state' and 'phaseOutSince' field.
* `fc0c7e43` feat(ui/search): Search using rel. id and added link to the release in the search result.
* `2ec0e6d9` feat(REST): Added new allDetails Parameter to List Projects and List Releases API to fetch records with all details.
* `c0bf7132` feat(CRView): Clearing Request Comments enhancements.
* `8528ecfe` feat(SplitComponentUI): Move Component data like releases and attachments from Source Component to Target Component.

### Corrections

* `9c01170b` fix(escapeXML): Added missing escapeXML, to prevent js script execution and rendering break due to single or double quotes, Added missing escapeXml to merge-split Component, merge releases, license details view, list-details-edit view of project, component and release.
* `887533ba` fix(ProjectModeration): Fixed isWriteActionAllowedOnProject check for project update, Fixed incorrect value for Visibility in Edit Project view which has existing moderation request.

## sw360-9.0.0-M1

This release brings new features which also change the data model. Therefore, a major version step is justified. Major new features are:

* Support for custom field layout using the referring Liferay mechanism, fully transparent with the REST API using additional data fields
* Changelog for changed data for projects, components and releases
* Reordered sections in detail view
* A completely new view *Clearing Status* offering tree and list view

Besides bug fixes and features correct bugs so far. In order to fix a bug with the REST API, note that a migration script should be executed. It corrects a missing value for the status of the release which is also now automatically set when creating releases using the REST API (and not only in the Web user interface).

### Features

* `a2e65103` feat(PreferenceUI): Enabled Email notification for CR
* `49311164` feat(ProjectUI): Custom Field for Additional data in Project
* `1d3423cb` feat(ReadmeOss): Filter linked project from ReadmeOss based on selection
* `03000401` feat(ProjectUI): Unified view of Linked Project and Releases, Clearing status, Linked Release Hierarchy. View includes tree view and list view
* `89714248` feat: Support custom fields in additionalData group in Component and Release page
* `04b57fd1` feat(ChangeLogs): Revision history of Document

### Corrections

* `fb09ccee` fix(MigrationScript): Update releases with empty clearingState to default value - NEW_CLEARING
* `7bbd4235` fix(ClearingStatus): Tree View Release name getting truncated, Sort for Project mainline state and Clearing State in List View fixed , added search filter
* `4c7b0e72` fix(ClearingStatusView): Fixed uneven button height, console error related to createVulnerabilityTable, takes lot of time to load Clearing status list view for large dataset.
* `d1c3731f` fix(ChangelogBasicInfoUI): Applied generic style and reordered the metadatas for Basic Info.
* `78bff1ba` fix(UI): Clearing Request and Obligations fixes
* `79f5c9d4` fix(mergeComponent): Prevent multiple releases with same name and version for a component, which may occur during merge component
* `a4b44107` fix: Resolve conflict
* `cd4cba10` fix(Changelog): Fixed missing fields like componentType in Changelog history
* `3ee65c9b` fix(REST): Added default value(NEW_CLEARING) for Clearing status while create and update Release
* `67875856` fix(spreadsheet-export): Project spreadsheet export returns blank spreadsheet
* `b91b9e2d` fix(ui): Release overview from component details
* `cd29922a` fix(UI): Clearing Request bug fix and improvements

### Infrastructure

* `79850290` chore(deps): Bump spring-security-core in /frontend/sw360-portlet
* `e1aabab1` chore(deps-dev): Bump dom4j in /backend/src/src-licenseinfo

## sw360-8.2.0-M2

Although there are only few commits listed below for this release, the change from 8.1 to 8.2 is huge: sw360 supports now an UI which can be extended with different languages.

With the initial pull request, the English and Vietnamese languages is supported. More languages can be supported. For this, a translation file must be added. Please see `README_LANG.md` in the root level of the project directory for more details.

Many thanks to the colleagues at Toshiba for providing this big feature to the community.

### Features

* `8bd91be` feat: SW360 support multi-language update after review
* `994ad5c` feat: SW360 support multi-language

### Corrections

* `ae45236` fix(mergeUI): Provided fix for error message on merge component, release, vendor.

## sw360-8.1.0-M1

A version upgrade is justified, because of a number of new features have been integrated: FOSSology scans can be now triggered over the SW360 REST API. By this feature, an upload, for example from sw360antenna, could also trigger the FOSSology scan right away. It requires FOSSology being integrated with sw360.

Another new endpoint is the query for SHA1 values of a file to check if that attachment is actually already found at some release. With this endpoint, one would not need to search for release names and version before making a new entry, but just search for the source code attachment using its SHA1 value to check if an upload has been performed already.

A third new feature is the ability to agree on a clearing job for the software components of a project or product. A project owner can now send to a clearing expert a request to perform the clearing of software components right from SW360.

### Features

* `bb9f2ba` feat(REST): Trigger FOSSology process and check status
* `99e23dc` feat(ObligationUI): Added new status fields for Obligation
* `d025c4a` feat(rest): Attachement sha1 improvement
* `9a53e7b` feat(ProjectUI): Project Clearing Report

### Corrections

* `7bd1fd5` fix(UI/REST): Remove Trailing and leading whitespace for all fields in component, release and project
* `a2a4b16` fix(components): components listing limited to 200 entries both in UI and excel spreadseet
* `0de1db1` fix(vulerability): vulnerability view breaks at backslash in description
* `83e6f28` fix(REST): Updated upload attachment documentation

### Chores

* `1fc2e0b` Add pull request tempalte and .github folder (11 days ago) <Stephanie.Neubauer@bosch.io>

## sw360-8.0.1-M1

There is some small but very substantial bug in 8.0.0, which prevents the user from creating records in special conditions. Therefore, version 8.0.0 is deprecated and replaced by version 8.0.1.

### Corrections

* `c20fa46` fix(component/release): Add component and release error in UI

## sw360-8.0.0-M1

It is not really that we like to ignore minor releases, but release 8 is coming because:

* changes in the DB for external id handling, pls see migration script: `scripts/migrations/016_update_byExternalIds_component_view.py`
* changes in the Thrift API, allowing for SPDX BOM import pls see: `libraries/lib-datahandler/src/main/thrift/projects.thrift`

And as a larger, very important feature, there is the SPDX BOM import there in a first version, adding two modes:

* Import a project with linked releases from a SPDX BOM file
* Import a list of components and releases from a SPDX BOM file

Moreover a very important feature or fix has been provided for ensuring that malformed REST requests do not lead to failure in the application. Previously, providing wrong typed references (for example: linking releases to a project) was accepted by the application and can lead to malfunction then. The following list lists the detailed changes since 7.0.1:

### New Features

* `712ba79` feat(rest): validate the linked document ids in the payload before updating it in the DB
* `f90fcc4` feat(bomImport): implement SPDX BOM import for projects and releases
* `24999ce` feat(AddProjectReleaseRelation): add a project release relation for source code snippets
* `48de678` feat(REST): Patch Releases to Project

### Corrections

* `d34d454` fix(ReleaseUI): fixed reload report in FOSSology Process
* `336534a` fix(REST): fixed search component by external id
* `bc28c54` fix(EditReleaseUI): Fixed missing functionality of button to delete release to release relation
* `e437a5b` fix(spreadsheet-export): fixed the secuence of values based on headers
* `4c0d5c9` fix(thrift): add should return ID on duplicate
* `1d65e70` fix(html): fix minor bugs and styling
* `b7a83d6` fix(ui): saving attachment usage issue for source code bundle and others

## sw360-7.0.1-M1

After tagging 7.0.0, we found two bugs to be corrected to provide a sound SW360. Therefore, here a new tagged version of sw360. Everyone should use 7.0.1-M1 instead of 7.0.0.

Adding rolling version since last tag will prepare automated tagging with incrementing patch level, retaining manual tagging for major and minor version only.

### Corrections

* `0dcd109` fix(ProjectUI: fixed blank / non-responsive screen on project
* `da677b5` fix(ui): fix issue #762

### Infrastructure

* `a37e24d` chore(readme): adding some more badges
* `f1a7c63`feat(chore): adding rolling versions based on commit count

## sw360-7.0.0-M1

The main reason for release version 7 is to have the license upgrade from EPL-1.0 to EPL-2.0. All contributing parties have submitted their consent by e-mail and on most cases also approved the referring pull request (https://github.com/eclipse/sw360/pull/756).

Another change which justifies a major version jump is the required view update in the couchdb. Please see https://github.com/eclipse/sw360/blob/master/scripts/migrations/README.md for more information when migrating from an older version. The view update allows users to configure the `My Projects` portlet.

### New Features

* `9b92795` feat(docs): relicensing from EPL-1.0 to EPL-2.0
* `66a4126` feat(Component/ReleaseUI): Added button to remove selected vendor for component and release
* `860aa3e` feat(ProjectMigration): script to migrate a project field to new value
* `bd99641` feat(REST): Add parameter to GET release by name
* `322c45d` feat(WelcomePageUI): display configurable content for guidelines on welcome page
* `abac231` feat(fossology-pull-report): Added the button to pull the already generated report from fossology
* `062c899` feat(HomePageUI): Listing of MyProjects is made configurable
* `9849cb0` feat(licenseinfo): Added filter to exclude releases based on selected relationship

### Corrections

* `2a52475` fix(ProjectUI): Show proper error msg ,when loading of project fails due to access or dependency not found
* `752bd78` fix(ProjectUI): fixed 'Project is temporarily unavailable' issue due to obligation feature
* `b32afd5` fix(ReleaseUI/REST): prevent cyclic link in release
* `0d2647d` fix(licenseinfo): White page while downloading license disclosure

### Infrastructure

* `d22aaaf` test: add script to start temporary couchdb with docker
* `df54014` chore(cleanup): drop unused and outdated code related to the codescoop integration

## sw360-6.0.0-M1

This release covers as the biggest change the new integration with the FOSSology REST API. It replaces the previous integration using an ssh login. It requires a migration of the couchdb database. More information about the scripts can be found in `scripts/migrations/README.md`.

Apart from changing the integration with FOSSology from ssh to the REST API, the entire data structure has been changed to be tool agnostic: A data structure for external tool requests replaces the info for the FOSSology upload. In future, albeit not supported today by the UI, also other tools could be integrated using the same data structure.

*Warning* Although the was much care for migrating existing data. It may happen with old datasets where source code attachments have been transferred to FOSSology using the ssh integration, the migration fails. For those datasets, the data must be changed manually. For example, just remove the status values.

*Warning* Migrations run per default in dry run mode, meaning that no changes are written to the database. After you have reviewed the changes (and checked that the scripts runs), you must change the `DRY_RUN` variable accordingly to `False`.

Two notable more features are provided by this release:

* Management for project obligations
* Merging release and vendor records added

### New Features

* `653a7e3` feat(ProjectUI): added project obligation logic on change of accepted license file
* `648755a` feat(REST): Added parameter to GET project by Group and Tag
* `8eae7d3` feat(rest): get attachmentUsages for a project
* `b8549de` feat(REST): linked release hierarchy is included in the response
* `1bc03f9` feat(Project-UI) License Obligation tracker at Project Level
* `1f506f2` feat(Rest): New end points for project/component/release usage summary
* `176557a` feat(moderation): Moderation requests to all clearing admin irrespective of their group
* `82977a0` feature(merge): add wizard for merging vendors
* `e476f39` feat(rest): Added support to add role category fields while creating project
* `86afeef` feat(Projects): enabled Project/Release mainline state change only for clearing admins
* `578f53c` feat(fossology-rest): replaced ssh communication to fossology with REST
* `d19f658` feat(external-tool-request): added general datastructure for external tool requests
* `71535e6` feat(Authorization): Added support to read keystore from central configuration
* `43bd667` feature(release): add release merge wizard

### Corrections

* `ca88b44` fix(ProjectUI): Added options to generate ReadmeOSS for main project only or main project with subprojects.
* `51bc423` fix(rest): Error getting component/project with unknown creator
* `7814e7e` fix(ProjectUI): Obligation view for changes in linked release attachment
* `255f54e` fix(ui): Added missing tooltip
* `00c3110` fix(businessrules): NPE in clearingStateSummaryComputer
* `6bb0cc2` fix(project): Keep release mainline state as it is while cloning project
* `7b488d5` fix(projectUI): NPE in SW360Utils.getApprovedClxAttachmentForRelease
* `7181861` fix(LicenseInfo): NPE in ProjectPortlet.prepareLicenseInfo and downloadLicenseInfo
* `7df48da` fix(rest): License information generation based on attachment usages from rest.
* `466185e` fix(project): prevent cyclic link in linked projects
* `dcc4192` fix(projectUI): NPE in ProjectDatabaseHandler.setReleaseRelations
* `6f02ae7` fix(component): incorrect release edit link in component edit page
* `20211c9` fix(component): component merge not working
* `e1921d7` Fix(Project UI): Removed 'Unknown' from Project Clearing Team dropdown
* `16c3452` fix(REST): added support for createdComment field for uploadAttachements
* `2e0d776` fix(Project/Admin): Set to default text feature is not working correctly for Obligation
* `aa71a06` fix(Componnet): ComponentType field should be mandatory
* `c7a0737` fix(links): Fixed the incorrect links

## sw360-5.1.0-M1

This release contains a number of corrections after the Liferay Portal 7.2 CE GA1 based release has been rolled out. Therefore it contains mostly corrections for the UI. In addition to these, also the REST API endpoints were further improved. The report generation has been improved: Now, external Ids can be added to the generated documents.

Because it contains many corrections, every 5.0.0-M1 installation should be updated to this release.

### New Features

* `c86c97b`	feat(License Disclosure): Change order of listed items in disclosure documents
* `82a45cf`	feat(license-disclosure): External Ids incorporated in the license disclosure
* `5b554ae`	feature(table-filter): add filter box, fix print

### Corrections

* `9b02a75`	fix(components): Recompute aggrated fields on save
* `17d90ee`	fix(DownloadLicenseInfo): Corrected license selection based on attachment selection on attachmentusage
* `d6d8540`	fix(EditRelease UI): Removed duplicate field 'Licenses' from edit release
* `b9be0e4`	fix(licenseDisclosure): Added acknowledgements in TEXT and Docx format of License Disclosure
* `b123c48`	fix(LicenseDisclosureDocument): Ordering and formating license disclosure document.
* `97008f3`	fix(merge): allow merging of complex fields, style improvements
* `cd4c788`	fix(merge): fix update conflict on component merge
* `c6b3838`	fix(merge): Some fields were not merged
* `1e6f424`	fix(Release-UI): Vertical scrollbar for link release to project popup
* `20fb3d2`	fix(ui): Added missing search box
* `dcd681b`	fix(vendor): fix view name used when editing vendors
* `abc6404`	fix(vulnerability): Vulnerability tab loading issue
* `dc0b9d6`	fix(fossology): fossology and fossolgy
* `4fe4d4f`	fix(Rest-API): Corrected 'createdBy' field value for Project and Component
* `eb15c85`	fix(Rest-API): Small fix around ProjectClearingState during create and update project
* `fae1c99`	fix(Rest-Component): Corrected all components by type rest end point
* `f7d204e`	fix(REST: Project) : Fixed error response for create project from rest
* `a2750bf`	fix(rest): Fixed get component API having default vendor id as empty

### Infrastructure

* `d9ff676`	chore(pom): change snapshot version from 6.0.0-SNAPSHOT to 5.1.0-SNAPSHOT
* `e59f8b3`	chores(config): Fix friendly URL for license page
* `81600f4`	chores(merge): Retain owner as moderator
* `a80b82c`	chores(pom): Update to next development version

## sw360-5.0.0-M1

This release is the first release using the Liferay Portal 7.2 CE GA1 release. The codebase of the portal project has been updated from the previously used Liferay 6.2 version. As this represents a huge change also to related areas (pom files, etc.), the sw360 5.0.0 is bascially a sw360 4.0.1 with the newer Liferay. The following commits have been applied:

### New Features

* `35165e6` feat(auth): script to add the unsafe default client directly to DB
* `4fd501c` feat(thrift): add timeout for thrift client

### Test, Documentation and Infrastructure

* `3c4d3ed` chores(all): Upgrade to Liferay 7.2 (Part I)
* `6657e79` chores(configuration): Update Liferay configuration
* `7fbd42e` chores(all): Upgrade to Liferay 7.2 (Part II)
* `52592bf` chores(build): add build plugin
* `7d9e30e` chores(deploy): add new deploy profile
* `1d5bff2` chores(liferay): Feedback from Liferay 7 review
* `36ae2c1` chores(build): Fix deploy profile
* `918d054` chores(configuration): allow external files
* `` chores(changelog): initial commit

### Corrections

* `deb868c` fix(tests): Use configured couch db url
* `da1f0b8` fix(search): make search logic consistent
* `1d830ee` fix(project): fix compare if no version is set
* `0c2a341` fix(Components): Fix naming component error (name's component contain...
* `c7f03c8` fix(rest): fix broken logic in updateProject
* `be90070` fix(rest): auth server is broken due to LifeRay api change

## sw360-4.0.1-M1

This release fixes a small issue at the project creation. It was added to have a good working sw360 4 release.

### Corrections

* `c7f03c8` fix(rest): fix broken logic in updateProject

## sw360-4.0.0-M1

Proudly announcing a new milestone release for SW360. We have many additions since the last release 3.3.0 in November 2018. The main reason why it turned into the 4.0.0, a major version change, was the change on the database model. According to our versioning guidelines, we have major release jumps when the DB changes. Please see below for details about how to deal with the change.

The release has the following new features:

* A first release of the project / product approval report, listing and maintaining obligations resulting from OSS use.
* Support for integration for single-sign-on and identity management server keycloak
* A lot of enhancements (new endpoints) to the REST API
* More management for using attachments (license information, source code)
* Starting to parse and show SPDX information in the Web UI
* Integration of Codescoop`s OSS library OSMAN.

### Comitters

There are many different contributors which lead to new releases a release, for example doing presentations and promoting sw360. If you count the committers who have commited since 3.3.0-M1 and this release, the credits for code go to the following persons:

```
akapti
alexbrdn
aratib
blaumeiser-at-bosch
bs-jokri
bs-matil
dreh23
greimela-si
hemarkus
henrik
imaykay
kallesoranko
lepokle
maierthomas
maxhbr
mcjaeger
nutanv1contr
smrutis1
sweetca
```

### Changes

#### New Features

Larger areas of improvements include the work on the REST API (see individual changes below) and on the reporting for projects, which includes now a project clearing report.

* `4b12200` feat(attachment-usage): Restrict users to change the attachment usage without any WRITE access
* `68f28f7` feat(attachment-usages): Take over the attachment usages from the original project, while cloning one.
* `29ba68d` feat(client-management): added support to dynamically manage oauth clients
* `4722f04` feat(codescoop): osman integration
* `923d236` feat(default vendor): added possibility to save a default vendor for components
* `e21d358` feat(duplicates): added support to prevent duplicate projects/components/releases
* `ca45db7` feat(homepage): show accepted releases in MyProjects portlet
* `093bc8a` feat(licenseinfo): Add version string to file name
* `fe58767` feat(licenseinfo): Use property for controlling license info generation
* `111e99d` feat(licenseInfoMigration): added manual migration script for license infos
* `28d252e` feat(licenses): add support for project-only obligations
* `ed7e9f9` feat(project): Reporting Improvements
* `4f2166a` feat(project): Reporting Improvements
* `33397be` feat(Projects): Added new field "domain" to project summary
* `65fa6d5` feat(Projects): display `uploadedBy` & `Relation` in Attachment Usages
* `1944686` feat(releaselink): add release to project from release view
* `477019b` feat(report): add common rules table
* `b46cb4d` feat(report): add common rules table
* `67975c2` feat(report): fill development detail and additional requirements table
* `2acd46d` feat(REST-Doc): Updated the REST API Documentation
* `2cdaa1c` feat(Rest-Project) : Added possibility to update project from rest endpoint.
* `2faffb9` feat(rest): add keycloak support for sw360 rest api
* `834e676` feat(rest): Added CORS module to fix CORS problems with JS clients
* `a666bc3` feat(rest): Added CORS module: fixes after review
* `d9f6164` feat(rest): Added missing fields to REST API json
* `5438233` feat(rest): Allow to search only by externalId-Key (without specific value)
* `b35b265` feat(rest): make screenName auth case insensitive
* `e270a28` feat(rest): REST Authentification with ScreenName
* `390fb16` feat(rest): Search by externalIds endpoints for releases and components
* `381469f` feat(rest): Updated response for GET requests on resource lists if there are no resources available
* `6821256` feat(rest): Whitelist fields in REST API response
* `2c68620` feat(rest): Whitelisting Fields in the REST API Response
* `eb0c44d` feat(search-dialog): improved multi item search dialog
* `1dc69ad` feat(spdx-import): added functionality to view and use spdx information
* `2b788b7` feat(spreadsheet): Added component categories field on spreadsheet export of Project with linked releases
* `45ba41e` feat(sso-oauth): added possibility to get oauth access tokens when pre authenticated
* `94971ec` feat(subproject licenses): added possibility to take over license selection from subproject
* `8ca3200` feat(tabview): added better navigation support for tabview
* `3bb68c9` feat(thrift): add http proxy for thrift clients
* `26401da` feat(thrift): add new `additionalData` Field for generic data storage
* `ee7b374` feat(todoMigration): migration script for todos
* `a903ba4` feat(UI-attachment): Create attachment bundle zip container, even for only one attachment
* `9a59372` feat(UI-Project): Jump to edit release from ProjectDetails
* `19bd0fa` feat(UI:PageTitle): Show selected Project/Component Name in Browser Tab
* `2f7474f` feat(ui): Send to fossology error message.

#### Corrections

* `ba57b76` fix: Security changes in source code
* `aa9ccf3` fix(attachment): Multiple attachment upload stall issue
* `94fedc4` fix(Attachments-UI):Restrict user from adding attachements with same file name
* `31deb6f` fix(chores): updated documentation including licenses file
* `862915f` fix(component edit): fixed an issue where external id and attachment changes were not saved
* `d10022c` fix(cve-search): disable tests by assume statement and refactor
* `8908b66` fix(license-import): add missing dependency
* `0cf598a` fix(license-todo): Adding TODOs to License
* `8fee825` fix(licenseinfo): Exclude old commons-lang3 dependencies
* `8ac21e0` fix(licenseinfo): NPE at Generate License Report
* `be69470` fix(Project UI): Fixed "Set To Default Text" feature for project license info header
* `144a8ac` fix(Project): Only users with Admin access should be allowed to edit a closed project
* `be38717` fix(ReleaseLink): Remove self link from LinkedReleases hierarchy
* `8015cc8` fix(report): adding coverage if content exceeds the max number of characters in cell
* `2fc4bd3` fix(report): corrections to report
* `0525fde` fix(report): fix indentation and message text
* `fb70f43` fix(report): Fix merge error, fix rest payload
* `c8d15ac` fix(REST API): Attachmentupload endpoint documentation
* `b3615b3` fix(rest): do not answer with 404 if resource list is empty
* `12931ff` fix(rest): Download licenseinfo file error
* `026cb34` fix(rest): Hiding unwanted fields in project listing response in REST
* `4a1f90c` fix(scripts): add missing dependency to scripts/install-thrift.sh
* `06d113d` fix(sso-oauth): feedback from review
* `00368cf` fix(treetables): fix inconsistent indentation in treetables
* `8ddce65` fix(UI-Release): UI error on duplicate release creation
* `7db8c86` fix(ui): After removing a task from Home page, the task is back in the list when navigating back
* `01453cb` fix(ui): datepicker date and year selection is made available
* `8cad8ea` fix(UI): Deleting submitted task under My Task Submission section.
* `4f07ca5` fix(ui): Fix infinity loop by expanding empty projects in AttachmentUsage
* `c07932b` fix(user export): fix Nullpointer Exception on user export
* `166b03d` fix(user): migrate completly from getOpenId -> getScreenname
* `20ea660` fix(users): write screenname into externalID field
* `6acf644` fix(vendors): Remove vendorId and vendor of release in case of deletion
* `6453b69` fix(vul-scheduler): fixed an issue where vulnerabilities were stored in the wrong db
* `c94e999` fix(wsimport): remove projects from components that are created
* `c54ef0e` fix(wsimport): small fixes and some refactoring for wsimport
* `e3c47ba` fix(wsimport):download url for releases
* `3cca3b8` fix(documentation): Fixed link to issue tracker in eclipse org
* `71c6f6f` fix(rest): Fix self link for user resource
* `c2b5f90` fix(licenses): added log message and handle GPL-2.0+ case when converting licenses
* `bbf55aa` fix(wsimport): removed unnecessary check

#### Test, Documentation and Infrastructure

The most important part on the infrastructure part is the change of the thrift compile to version 0.11.0. This has an impact to all, because an update of the installed thrift compiler is required from the previous version for all machines where the sw360 projects needs to build. Note that also the ektrop lib has been updated as well as the webjars which include the Java script components for the Web UI.

* `7128acd` chore(common): Mail service sends notifications asynchronous
* `bdd45d2` chore(rm): Change Thrift Version in Readme
* `c4228b0` chore(thrift): update thrift version to 0.11.0
* `7089e19` chore(thrift): use install/fast make target
* `5ba0ebf` chore(ui): Auto resize textarea in project view and edit mode
* `517faaa` chore(ui): Display banner warning for IE
* `0864e14` chore(ui): Improve lucene search logic for project version
* `f51c4af` chore(ui): Some fixes for UI regarding search and filters
* `abf5be7` chore(vulnerabilities): Linked releases can be empty or null (rest create project)
* `b6da7ca` chores(developer): remove developer tag in pom.xml
* `d4d522d` chores(quick-deploy): add quick deploy for portlet
* `165f9ca` chore(REST): add documentation for Licenses in Releases
* `53ae7b0` refactor(db-bridge): updated ektorp library version to current 1.5.0
* `0632505` refactor(velocity): update to new version
* `6e8c349` refactor(webjars): update versions of webjars

#### Database Schema Updates

Because of changes in the couchdb schema you likely need to run a migration script. Please find more information here: `sw360/scripts/migrations/`, in summary, you will need to update in the database:

* Changes to the way how the selected licenses and resulting attachment usage information is stored leads to the need to execute `011_migrate_attachment_usages_license_info.py`.
* An identified for a todo was not used, but it was changed to title, so execute `012_migrate_todoid_to_title.py`.

## sw360-3.3.0-M1

### New Features

* `48741ac` feat(rest): Token Generate with API Keys implementation (9 days ago)
* `a20a225` feat(licenseImport): fix and improve
* `26e4c55` feat(rest): Add externalId endpoint (projects) to REST API
* `20e4472` feat(projects): add a flag to enable/disable displaying project's vulnerabilities
* `0a3a636` feat(wsimport): Whitesource import service
* `1386a75` feat(rest): Specify properties dynamically in GET /releases
* `7918a40` feat(rest) Added route DELETE /releases/{ID},{ID2} to delete releases
* `8d36000` feat(rest): Update REST Attachment endpoints and documentation
* `c55c5f7` feat(rest) Paging/Sorting for GET /components, response contains pagination...
* `dd7025a` feat(attachments): enable viewing/editing of attachment usages...
* `dc1be63` feat(rest) Route PATCH /release/{id} added to update an existing release
* `ed79f9a` feature: codescoop integration
* `590841b` feat(rest) Batch-Deletion for components
* `5933bb7` feat(rest) Route PATCH /component/{id} added to update an existing component
* `cc5a5a1` feat(search): Improve lucene search logic and handling of results
* `f9f6604` feat(licenses): allow to create unchecked licenses
* `897acbf` feat(rest) Specify required fields for components in GET /components
* `0ed834a` feat(rest): Read client id and client secret from configuration file
* `7fa5164` feat(ui): Add preferred external id keys for projects, components and releases
* `0eb74f9` feat(ui): Pagination of entries in project and component view
* `5581b19` feat(release): Add project mainline state to export spreadsheet (clearing status)

### Corrections

* `5ddf781` fix(license): fix problem in editing licenses
* `06ea9d0` fix(rest): GET /components response will contain all components...
* `942f263` fix(projects): prevent duplicate attachment usages from crashing project display
* `0f936d7` fix(wsimport): add lar file
* `f145f0b` fix(rest): Correct REST embedded User to prevent error messages
* `c2c0afe` fix(rest): Show attachments as embedded resource list
* `187756b` fix(projects): fix assertion exception when requesting attachment uses with empty...
* `ffd6884` fix(licenseInfo): remove the unnecessary license text input field from license info...
* `90791fc` fix(rest): Trying to sort components by an unsupported property causes NPE
* `74c6512` fix(projects): Enable phrase search for group and tag in projects
* `a4a4244` fix(components): Remove updateOnlyRequested condition
* `47045ad` fix(component): No update for all component properties if they are not in request
* `d7c6fec` fix(licenseinfo): Update merge handling for licenseInfo objects
* `02d1289` fix(search): impose the defined search limit on all searches by default
* `f844a42` fix(attachments): Set content encoding to identity only for gzip files
* `4b7a2f3` fix(attachments): Set content encoding to identity in case of gzip files
* `c19298b` fix(licenses): Validate obligation list in LicenseDatabaseHandler
* `7e75dfb` fix(moderation): Add external id map to moderation request
* `4f7b441` fix(releases): Show release summary if the search text is empty
* `f28df1b` fix(search): Remove special characters in lucene search
* `48ad171` fix(datahandler): Handle duplicate names in source code bundle generation...
* `a149ff9` fix(user): Change user id field to optional
* `1b7aa8a` fix(ui): Fix table styling for components and projects
* `54e5286` fix(users): handle external change of user email address by storing...
* `4bfaea3` fix(home): Truncate long document names in homepage datatables
* `b70bc7f` fix(test): replace "BLACK_HOLE_ADDRESS" with real one
* `e693af5` fix(test): add IOException to the expected ones in BlackHole test
* `a1f8433` fix(attachments): Allows to set attachments for source bundle generation

### General Clean Up and Infrastructure

* `7d41a20` chore(vulnerabilities): Improve handling of null values in lastUpdate
* `d553979` chore(licenseinfo): Add separate DOCX template for reports
* `56834d7` chore(rest): Change docs reference in HAL Browser
* `7ffab39` chore: move attachments db classes to common
* `c638bb8` chore(rakefile): drop Rakefile, since it is unused and partially does no longer work
* `3da002e` chore(moderation): Adjust footer length with datatable width (columns)
* `ba44539` chore(projects): Remove default value for clearingTeam in projects
* `e480824` chore(datahandler): Fix typo Repostitory to Repository
* `bc4128a` chore(components): Autoset ECC options should check if component is OSS
* `59cf17a` chore(projects): Change the file name of export spreadsheet
* `756d7b9` chore(rest): Add delivery start date to REST API guide
* `37b61cd` chore(docs): removing orphan architecture document to wiki
* `ae16c73` chore(config): Restore sw360.properties configuration file
* `1c156ce` chore(travis): Add travis configuration file to project
* `848c233` chore(config): Change sw360portal specific links because of new repository
* `69a4fd7` chore(git): restore .gitignore that's gone missing during move to eclipse repository

## License

This program and the accompanying materials are made
available under the terms of the Eclipse Public License 2.0
which is available at https://www.eclipse.org/legal/epl-2.0/

SPDX-License-Identifier: EPL-2.0
