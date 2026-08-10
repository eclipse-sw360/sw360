---
name: PrivateLink access request
about: Request that an AWS account be added to the SW360 PrivateLink endpoint service
labels: Operation
---

#### Before you start

- Read the setup guide first:
  https://code.siemens.com/sw360/sw360portal/-/wikis/Operations-Manual/AWS-PrivateLink
- The SW360 team only adds your **AWS account** to the endpoint service allow-list.
  You create and operate the interface VPC endpoint, security groups and Route 53
  private hosted zones in your own account.
- Supported consumer regions are `eu-central-1` and `eu-west-1`.
- PrivateLink is a network path only. It does not replace SW360 authentication.
  REST credentials are requested separately with the
  [token request template](https://code.siemens.com/sw360/sw360portal/-/issues/new?issuable_template=sw360_token_request).

Please fill in the template below. All fields in section 1 are mandatory.

#### 1. Request details

- AWS account number (12 digits) that will create the interface VPC endpoint:
- Consumer AWS region (`eu-central-1` / `eu-west-1`):
- CISO email of the requesting organization:
- Technical contact email(s) - at least one, one per line:
  -
- Description - why PrivateLink is needed, and for which Business Unit / organization:
- Services to be consumed:
  - [ ] `sw360.siemens.com` (production)
  - [ ] `stage.sw360.siemens.com` (staging)
  - [ ] `fossology.siemens.com` (production)
  - [ ] `stage.fossology.siemens.com` (staging)
  - [ ] Others (please specify)

#### 2. Confirmation by the requester

- [ ] The AWS account number above is correct and belongs to my organization.
- [ ] The CISO named above is aware of this request.
- [ ] The technical contacts above are reachable for operational topics
      (maintenance, incidents, decommissioning).
- [ ] My consumer region is supported.
- [ ] I understand that only TCP/443 to the listed host names is exposed, and that no
      direct VPC access, VPC peering or transit gateway attachment is provided.

#### 3. For the SW360 operations team

Follow the onboarding procedure in the infrastructure repository:
https://code.siemens.com/sw360/infra/infra-sw360#privatelink-customer-onboarding

- [ ] Requester details verified (account number, CISO, technical contacts, purpose).
- [ ] Consumer AWS account added to the endpoint service allow-list.
- [ ] Consumer region supported by the endpoint service.
- [ ] Infrastructure change reviewed and applied via CI.
- [ ] Endpoint service name shared with the requester in this issue.
- [ ] Requester confirmed that the endpoint is `Available` and the connectivity test
      from the setup guide passed.

/label ~Operation

