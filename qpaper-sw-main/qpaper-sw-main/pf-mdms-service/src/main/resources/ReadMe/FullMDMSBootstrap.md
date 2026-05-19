# Backend Setup

To set up all backend services and perform a complete MDMS bootstrap, please follow the steps below:

---

## 📌 Prerequisites

1. Clone the Census repository from:  
   👉 **[https://github.com/belsoftware/census.git](https://github.com/belsoftware/census.git)**

2. Run the following backend services:
   - **1. pf-mdms-service**  
   - **2. pf-user-service**  
   - **3. census-business-service**
   - **4. pf-wf-service**

---

## ⚡ Full MDMS Bootstrap Steps

### 1. MDMS Service

- Open the **Postman** application.
- Import the **MDMS** Postman collection from the path:  
  `pf-mdms-service/../../resources`
- In the collection, navigate to:  
  `Common -> Common Request`
- Import the Excel sheet:  
full_mdms_start_template.xlsx
- Call the Request.

#### Key Parameters:

- **`actionType`** (Mandatory)  
  - `"DELETE_AND_UPDATE"`: Removes **all** existing roles, tenants, user instances, resources, and access permissions from the database before creating new ones.  
    *(Use with caution in production!)*

- **`filterSheets`** (Mandatory) – Allows **targeted** deletion and recreation of specific components:  
  | Value | Effect |
  |-------|--------|
  | `"tenantRole_userRole"` | Deletes existing **roles** and **test user instances**, then recreates them. |
  | `"tenant"` | Deletes existing **tenants**, then recreates them. |
  | `"resources_and_accessList"` | Deletes existing **resources** and their **access permissions**, then recreates them. |
  | `"modules"` | Deletes existing **modules** and their mappings, then recreates them. |
  | `"departments"` | Deletes existing **departments**, then recreates them. |

> **Tip**: Use `filterSheets` to perform **partial bootstrapping** without affecting unrelated data. Combine multiple values as a comma-separated string if needed (check API docs for support).

This will generate the full MDMS structure including:
- Test users across all levels and tenants
- Resources with access configurations
- All necessary modules

---

### 2. Business Service

- Open the **Postman** application.
- Import the **CENSUS** Postman collection from the path:  
`census-business-service/../../resources`
- In the collection, go to:  
`Bulk LGD Creation Request`
- Import the Excel sheet:  
final_rural_data.xlsx
- Call the Request.

This will:
- Import LGD data into the database (specifically into the `Identification Particular` table)
- Create corresponding tenant instances

---

### 3. User Service

- Open the **Postman** application.
- Import the **EMPLOYEE** Postman collection from the path:  
`pf-user-service/../../resources`

#### For Admin-Level Users:
- Navigate to:  
`Bulk Creation RequestV1`
- Import the Excel sheet:  
`Template Other Levels Emp Creation.xlsx`
- Call the Request.

*(Located at `pf-user-service/../../resources/census_related`)*

#### For Enumerators and Supervisors:
- Navigate to:  
`Bulk Creation RequestV2`
- Import the Excel sheet:  
 `Template Enumerators Supervisors Emp Creation - 215474 - Anugondanahalli.xlsx`  
     - In the `requestInfo`, set:
       - `selectedTenantId` = `MIN-KNK-BUA-HAT-HST-ADL-215474`  
       - `selectedRoleIds` = `MINISTRY.STATE.DISTRICT.SUB_DISTRICT.DEV_BLOCK.GRAM_PANCHAYAT`
- Call the Request.


- Navigate to:  
`Bulk Creation RequestV2`
- Import the Excel sheet:
 `Template Enumerators Supervisors Emp Creation - 215475 - Bylanarasapura.xlsx`  
     - In the `requestInfo`, set:
       - `selectedTenantId` = `MIN-KNK-BUA-HAT-HST-BRR-215475`  
       - `selectedRoleIds` = `MINISTRY.STATE.DISTRICT.SUB_DISTRICT.DEV_BLOCK.GRAM_PANCHAYAT`
- Call the Request.
*(Located at `pf-user-service/../../resources/census_related`)*

This will import all employee data (admins, enumerators, and supervisors) into the system.

### 4. Workflow Service

- Open the **Postman** application.
- Import the **WF** Postman collection from the path:  
`pf-wf-service/../../resources`
- In the imported collection, navigate to the **WF-DEFINITION** folder.  
- Open the **Create Request** request.  
- For each of the following JSON files, perform the steps below:  
   - `irs-wf-definition1.json`  
   - `irs-wf-definition2.json`

**Steps for each file:**
- Open the file from the directory:  
  `pf-wf-service/../../resources/census-related`
- Copy the complete JSON content.  
- Paste it into the request body of the **Create Request** in Postman.  
- Send the request.

#### Result:
This will import the **Workflow Definitions for Census IRS data** into the database.

---
