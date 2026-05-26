<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import AppLayout from '../../components/layout/AppLayout.vue'
import {
  NDataTable, NButton, NDrawer, NDrawerContent, NCard, NSpace, NTag, useMessage,
  NForm, NFormItem, NInput, NSelect, NSwitch, NDivider, NPopconfirm,
  NGi, NGrid, NScrollbar, NH3, NText,
} from 'naive-ui'
import client from '../../api/client'

interface Provider {
  id: number; name: string; slug: string; icon: string; enabled: boolean
  clientId: string; clientSecret: string
  authorizationEndpoint: string; tokenEndpoint: string; userInfoEndpoint: string
  scopes: string; userIdField: string; usernameField: string
  displayNameField: string; emailField: string
  wellKnown: string; authStyle: number
  accessPolicy: string; accessDeniedMessage: string
}

const message = useMessage()
const providers = ref<Provider[]>([])
const loading = ref(false)

const showDrawer = ref(false)
const editing = ref<Provider | null>(null)
const form = ref<any>(defaultForm())
const saving = ref(false)
const discoveryUrl = ref('')
const discoveryLoading = ref(false)

function defaultForm() {
  return {
    name: '', slug: '', icon: '', enabled: false,
    clientId: '', clientSecret: '',
    authorizationEndpoint: '', tokenEndpoint: '', userInfoEndpoint: '',
    scopes: 'openid profile email', userIdField: 'id',
    usernameField: 'username', displayNameField: 'name', emailField: 'email',
    wellKnown: '', authStyle: 1,
    accessPolicy: '', accessDeniedMessage: '',
  }
}

const authStyleOpts = [
  { label: 'Auto Detect', value: 0 },
  { label: 'Params (POST body)', value: 1 },
  { label: 'Header (Basic Auth)', value: 2 },
]

const columns = [
  {
    title: '名称', key: 'name', width: 150,
    render(row: Provider) { return h('span', { style: { fontWeight: 600 } }, row.name) },
  },
  {
    title: 'Slug', key: 'slug', width: 100,
    render(row: Provider) { return h('code', { style: { fontSize: '12px' } }, row.slug) },
  },
  {
    title: '状态', key: 'enabled', width: 80,
    render(row: Provider) {
      return h(NTag, { type: row.enabled ? 'success' : 'default', size: 'small', bordered: false, round: true },
        { default: () => row.enabled ? '启用' : '禁用' })
    },
  },
  {
    title: '认证端点', key: 'authorizationEndpoint', ellipsis: { tooltip: true }, width: 200,
    render(row: Provider) { return h('span', { style: { fontSize: '13px' } }, row.authorizationEndpoint) },
  },
  {
    title: 'Auth Style', key: 'authStyle', width: 110,
    render(r: Provider) { return authStyleOpts.find(o => o.value === r.authStyle)?.label || String(r.authStyle) },
  },
  {
    title: '操作', key: 'actions', width: 140,
    render(row: Provider) {
      return h(NSpace, { size: 'small' }, {
        default: () => [
          h(NButton, { size: 'small', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
          h(NPopconfirm, { onPositiveClick: () => doDelete(row.id) }, {
            default: () => '确定删除此提供商？',
            trigger: () => h(NButton, { size: 'small', quaternary: true, type: 'error' }, { default: () => '删除' }),
          }),
        ],
      })
    },
  },
]

onMounted(() => fetchProviders())

async function fetchProviders() {
  loading.value = true
  try {
    const { data } = await client.get('/api/admin/oauth')
    if (data.success) providers.value = data.data
  } finally { loading.value = false }
}

function openCreate() {
  editing.value = null
  form.value = defaultForm()
  discoveryUrl.value = ''
  showDrawer.value = true
}

function openEdit(p: Provider) {
  editing.value = p
  form.value = {
    name: p.name, slug: p.slug, icon: p.icon || '', enabled: p.enabled,
    clientId: p.clientId, clientSecret: '',
    authorizationEndpoint: p.authorizationEndpoint,
    tokenEndpoint: p.tokenEndpoint,
    userInfoEndpoint: p.userInfoEndpoint,
    scopes: p.scopes || '', userIdField: p.userIdField || 'id',
    usernameField: p.usernameField || 'username',
    displayNameField: p.displayNameField || 'name',
    emailField: p.emailField || 'email',
    wellKnown: p.wellKnown || '', authStyle: p.authStyle ?? 1,
    accessPolicy: p.accessPolicy || '',
    accessDeniedMessage: p.accessDeniedMessage || '',
  }
  discoveryUrl.value = ''
  showDrawer.value = true
}

async function handleSave() {
  if (!form.value.name || !form.value.slug) {
    message.warning('名称和 Slug 为必填项')
    return
  }
  saving.value = true
  try {
    if (editing.value) {
      const { data } = await client.put(`/api/admin/oauth/${editing.value.id}`, form.value)
      if (data.success) { message.success('更新成功'); showDrawer.value = false; fetchProviders() }
      else message.error(data.message)
    } else {
      const { data } = await client.post('/api/admin/oauth', form.value)
      if (data.success) { message.success('创建成功'); showDrawer.value = false; fetchProviders() }
      else message.error(data.message)
    }
  } finally { saving.value = false }
}

async function doDelete(id: number) {
  const { data } = await client.delete(`/api/admin/oauth/${id}`)
  if (data.success) { message.success('删除成功'); fetchProviders() }
  else message.error(data.message)
}

async function fetchDiscovery() {
  if (!discoveryUrl.value && !form.value.wellKnown) {
    message.warning('请输入 Discovery URL 或 Issuer URL')
    return
  }
  discoveryLoading.value = true
  try {
    const { data } = await client.post('/api/admin/oauth/discovery', {
      wellKnownUrl: discoveryUrl.value || undefined,
      issuerUrl: !discoveryUrl.value ? form.value.wellKnown : undefined,
    })
    if (data.success && data.data?.discovery) {
      const d = data.data.discovery
      form.value.authorizationEndpoint = d.authorization_endpoint || ''
      form.value.tokenEndpoint = d.token_endpoint || ''
      form.value.userInfoEndpoint = d.user_info_endpoint || ''
      form.value.scopes = (d.scopes_supported || ['openid']).join(' ')
      message.success('已自动填充 OIDC 端点配置')
    } else {
      message.error(data.message || 'Discovery 获取失败')
    }
  } finally { discoveryLoading.value = false }
}
</script>

<template>
  <AppLayout>
    <div class="page-header">
      <div>
        <h1 class="page-title">自定义 OAuth</h1>
        <p class="page-subtitle">配置任意 OAuth 2.0 / OIDC 身份提供商，用户即可通过该提供商登录</p>
      </div>
      <n-button type="primary" size="large" @click="openCreate" style="font-weight:600">
        添加提供商
      </n-button>
    </div>

    <n-card :bordered="true" class="content-card">
      <n-dataTable :columns="columns" :data="providers" :loading="loading"
        :bordered="false" size="small" :row-class-name="() => 'table-row'" />
    </n-card>

    <!-- Drawer for Create/Edit -->
    <n-drawer v-model:show="showDrawer" :width="640" placement="right">
      <n-drawer-content :title="editing ? '编辑 OAuth 提供商' : '添加 OAuth 提供商'" closable>
        <n-scrollbar style="max-height:calc(100vh - 140px)">
          <div class="drawer-body">

            <!-- Basic info -->
            <div class="section">
              <h3 class="section-title">基本信息</h3>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-grid :cols="2" :x-gap="20">
                  <n-gi>
                    <n-form-item label="显示名称" required>
                      <n-input v-model:value="form.name" placeholder="例如: 自建 GitLab" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="标识符 (Slug)" required>
                      <n-input v-model:value="form.slug" placeholder="例如: gitlab" :disabled="!!editing" />
                    </n-form-item>
                  </n-gi>
                </n-grid>
                <n-form-item label="状态">
                  <div style="display:flex;align-items:center;gap:10px">
                    <n-switch v-model:value="form.enabled" />
                    <span class="field-hint">{{ form.enabled ? '已启用 — 用户可见此登录方式' : '已禁用 — 用户不可见' }}</span>
                  </div>
                </n-form-item>
              </n-form>
            </div>

            <!-- Credentials -->
            <div class="section">
              <h3 class="section-title">应用凭据</h3>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-grid :cols="2" :x-gap="20">
                  <n-gi>
                    <n-form-item label="Client ID" required>
                      <n-input v-model:value="form.clientId" placeholder="从 OAuth 提供商获取" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="Client Secret" required>
                      <n-input v-model:value="form.clientSecret" type="password" placeholder="从 OAuth 提供商获取" />
                    </n-form-item>
                  </n-gi>
                </n-grid>
              </n-form>
            </div>

            <!-- OIDC Discovery -->
            <div class="section section-muted">
              <h3 class="section-title">OIDC 自动发现（可选）</h3>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-grid :cols="2" :x-gap="20">
                  <n-gi>
                    <n-form-item label="Discovery URL">
                      <n-input v-model:value="discoveryUrl" placeholder="https://issuer/.well-known/openid-configuration" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="Issuer URL">
                      <n-input v-model:value="form.wellKnown" placeholder="或直接填入 Issuer URL" />
                    </n-form-item>
                  </n-gi>
                </n-grid>
                <n-button @click="fetchDiscovery" :loading="discoveryLoading" secondary type="primary" ghost>
                  自动填充端点配置
                </n-button>
              </n-form>
            </div>

            <!-- Endpoints -->
            <div class="section">
              <h3 class="section-title">端点配置</h3>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-form-item label="Authorization Endpoint" required>
                  <n-input v-model:value="form.authorizationEndpoint" placeholder="https://provider.com/oauth/authorize" />
                </n-form-item>
                <n-form-item label="Token Endpoint" required>
                  <n-input v-model:value="form.tokenEndpoint" placeholder="https://provider.com/oauth/token" />
                </n-form-item>
                <n-form-item label="UserInfo Endpoint" required>
                  <n-input v-model:value="form.userInfoEndpoint" placeholder="https://provider.com/oauth/userinfo" />
                </n-form-item>
                <n-grid :cols="2" :x-gap="20">
                  <n-gi>
                    <n-form-item label="Scopes">
                      <n-input v-model:value="form.scopes" placeholder="openid profile email" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="Auth Style">
                      <n-select v-model:value="form.authStyle" :options="authStyleOpts" />
                    </n-form-item>
                  </n-gi>
                </n-grid>
              </n-form>
            </div>

            <!-- Field mapping -->
            <div class="section">
              <h3 class="section-title">用户信息字段映射</h3>
              <p class="section-desc">指定从 UserInfo 响应 JSON 中提取字段的路径，支持点号分隔的嵌套路径（如 data.user.id）</p>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-grid :cols="2" :x-gap="20">
                  <n-gi>
                    <n-form-item label="用户 ID 字段">
                      <n-input v-model:value="form.userIdField" placeholder="id" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="用户名字段">
                      <n-input v-model:value="form.usernameField" placeholder="username" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="显示名称字段">
                      <n-input v-model:value="form.displayNameField" placeholder="name" />
                    </n-form-item>
                  </n-gi>
                  <n-gi>
                    <n-form-item label="邮箱字段">
                      <n-input v-model:value="form.emailField" placeholder="email" />
                    </n-form-item>
                  </n-gi>
                </n-grid>
              </n-form>
            </div>

            <!-- Access Policy -->
            <div class="section">
              <h3 class="section-title">访问策略（可选）</h3>
              <p class="section-desc">通过 JSON 规则控制哪些用户可以通过此提供商登录。支持 and/or 逻辑组，操作符：eq, ne, gt, lt, gte, lte, in, not_in, contains, not_contains, exists, not_exists。</p>
              <n-form label-placement="top" :label-width="0" size="large">
                <n-form-item label="策略 JSON">
                  <n-input v-model:value="form.accessPolicy" type="textarea" :rows="4"
                    placeholder='{"logic":"and","conditions":[{"field":"email_verified","op":"eq","value":true}]}' />
                </n-form-item>
                <n-form-item label="拒绝访问提示语">
                  <n-input v-model:value="form.accessDeniedMessage" placeholder="您在 {{provider}} 的账户不符合访问要求" />
                </n-form-item>
              </n-form>
            </div>

          </div>
        </n-scrollbar>

        <template #footer>
          <div class="drawer-footer">
            <n-button size="large" @click="showDrawer = false">取消</n-button>
            <n-button type="primary" size="large" @click="handleSave" :loading="saving" style="min-width:120px;font-weight:600">
              {{ editing ? '保存修改' : '创建提供商' }}
            </n-button>
          </div>
        </template>
      </n-drawer-content>
    </n-drawer>
  </AppLayout>
</template>

<style scoped>
.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-title { font-size: 24px; font-weight: 700; margin: 0; }
.page-subtitle { margin: 4px 0 0; color: #94a3b8; font-size: 14px; }
.content-card { border-radius: 12px; }

/* Table */
:deep(.table-row) { cursor: default; }

/* Drawer */
.drawer-body {
  padding: 0 4px 24px 0;
}

.section {
  margin-bottom: 32px;
}
.section:last-child {
  margin-bottom: 0;
}
.section-muted {
  background: #f8fafc;
  border: 1px solid #f1f5f9;
  border-radius: 12px;
  padding: 20px;
  margin-left: -12px;
  margin-right: -12px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
  margin: 0 0 4px;
}
.section-desc {
  font-size: 13px;
  color: #94a3b8;
  margin: 0 0 16px;
  line-height: 1.6;
}

.field-hint {
  font-size: 13px;
  color: #94a3b8;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
