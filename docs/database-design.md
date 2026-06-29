# データベース設計: お掃除管理システム

## 1. 設計方針
- サイト単位で清掃項目と清掃計画を分離する。
- 「計画」と「実施結果」は同じ明細テーブルで管理し、一覧画面と結果表をそのまま参照できるようにする。
- 全員参加型の当番運用を支えるため、ユーザーとサイト所属を分ける。
- 自動割り当ての公平性を担保するため、サイトごとの割当状態を保持できるようにする。

## 2. ER 概要
- `sites` 1 --- N `site_members`
- `users` 1 --- N `site_members`
- `sites` 1 --- N `cleaning_items`
- `sites` 1 --- N `cleaning_plans`
- `cleaning_plans` 1 --- N `cleaning_plan_items`
- `cleaning_items` 1 --- N `cleaning_plan_items`
- `users` 1 --- N `cleaning_plan_items`（担当者・実施者）

## 3. テーブル設計

### 3.1 sites
サイト情報を管理するマスタ。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | サイトID |
| site_name | VARCHAR(100) | Yes | UNIQUE | サイト名 |
| description | VARCHAR(255) | No |  | サイト説明 |
| active_flag | BOOLEAN | Yes | DEFAULT TRUE | 利用中フラグ |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |
| deleted_at | TIMESTAMP | No |  | 論理削除日時 |

### 3.2 users
参加者情報を管理するマスタ。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | ユーザーID |
| user_code | VARCHAR(50) | Yes | UNIQUE | 社員番号やログインIDなどの識別子 |
| user_name | VARCHAR(100) | Yes |  | 表示名 |
| email | VARCHAR(255) | No |  | メールアドレス |
| active_flag | BOOLEAN | Yes | DEFAULT TRUE | 利用中フラグ |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |
| deleted_at | TIMESTAMP | No |  | 論理削除日時 |

### 3.3 site_members
サイトごとの参加者を管理する中間テーブル。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | 所属ID |
| site_id | BIGINT | Yes | FK | `sites.id` |
| user_id | BIGINT | Yes | FK | `users.id` |
| join_date | DATE | No |  | 所属開始日 |
| leave_date | DATE | No |  | 所属終了日 |
| active_flag | BOOLEAN | Yes | DEFAULT TRUE | 所属中フラグ |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |
| deleted_at | TIMESTAMP | No |  | 論理削除日時 |

制約:
- `UNIQUE(site_id, user_id)`

### 3.4 cleaning_items
サイトごとの清掃項目を管理するマスタ。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | 清掃項目ID |
| site_id | BIGINT | Yes | FK | `sites.id` |
| item_name | VARCHAR(100) | Yes |  | 清掃項目名 |
| description | VARCHAR(255) | No |  | 補足説明 |
| sort_order | INTEGER | Yes | DEFAULT 0 | 表示順 |
| active_flag | BOOLEAN | Yes | DEFAULT TRUE | 利用中フラグ |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |
| deleted_at | TIMESTAMP | No |  | 論理削除日時 |

制約:
- `UNIQUE(site_id, item_name)`

### 3.5 cleaning_plans
サイト単位の清掃計画を管理するヘッダ。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | 計画ID |
| site_id | BIGINT | Yes | FK | `sites.id` |
| plan_name | VARCHAR(100) | Yes |  | 計画名 |
| period_type | VARCHAR(20) | Yes |  | `WEEKLY` / `MONTHLY` / `ADHOC` など |
| start_date | DATE | Yes |  | 計画開始日 |
| end_date | DATE | No |  | 計画終了日 |
| status | VARCHAR(20) | Yes |  | `DRAFT` / `PUBLISHED` / `CLOSED` |
| created_by_user_id | BIGINT | No | FK | 作成者 |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |
| deleted_at | TIMESTAMP | No |  | 論理削除日時 |

### 3.6 cleaning_plan_items
清掃計画の明細。担当割り当てと実施結果を保持する。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| id | BIGINT | Yes | PK | 明細ID |
| cleaning_plan_id | BIGINT | Yes | FK | `cleaning_plans.id` |
| cleaning_item_id | BIGINT | Yes | FK | `cleaning_items.id` |
| scheduled_date | DATE | Yes |  | 実施予定日 |
| assignee_user_id | BIGINT | No | FK | 担当者 |
| assignment_method | VARCHAR(20) | Yes |  | `AUTO` / `MANUAL` |
| status | VARCHAR(20) | Yes |  | `PENDING` / `COMPLETED` / `SKIPPED` |
| completed_at | TIMESTAMP | No |  | 実施完了日時 |
| completed_by_user_id | BIGINT | No | FK | 実施した人 |
| result_note | VARCHAR(255) | No |  | 実施メモ |
| created_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 作成日時 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |

制約:
- `UNIQUE(cleaning_plan_id, cleaning_item_id, scheduled_date)`

### 3.7 site_rotation_states
自動割り当ての公平性を保つための補助テーブル。

| カラム名 | 型 | NOT NULL | 制約 | 説明 |
|----------|----|----------|------|------|
| site_id | BIGINT | Yes | PK, FK | `sites.id` |
| last_assigned_user_id | BIGINT | No | FK | 最後に割り当てたユーザー |
| rotation_cursor | INTEGER | Yes | DEFAULT 0 | 次に割り当てる基準位置 |
| updated_at | TIMESTAMP | Yes | DEFAULT CURRENT_TIMESTAMP | 更新日時 |

## 4. 主要な制約
- サイト名、ユーザー識別子、サイト内の清掃項目名は一意にする。
- サイト所属は `site_members` で管理し、同一ユーザーが複数サイトに所属できるようにする。
- 清掃計画の明細は `cleaning_plan_items` で管理し、予定と結果を同じレコードで追跡する。
- 自動割り当ての際は `site_rotation_states` と `site_members` を使って公平にローテーションする。

## 5. 想定インデックス
- `cleaning_items(site_id, deleted_at, sort_order)`
- `cleaning_plans(site_id, start_date, status)`
- `cleaning_plan_items(cleaning_plan_id, scheduled_date)`
- `cleaning_plan_items(assignee_user_id, status)`
- `site_members(site_id, active_flag)`

## 6. 画面との対応
- 清掃項目管理
  - `sites`
  - `cleaning_items`
- 清掃当番割り当て
  - `site_members`
  - `site_rotation_states`
  - `cleaning_plan_items`
- 実施状況確認
  - `cleaning_plan_items`
- サイト別清掃計画
  - `cleaning_plans`
  - `cleaning_plan_items`
