<script setup lang="ts">
import { NConfigProvider, NMessageProvider, NDialogProvider, NNotificationProvider, zhCN, dateZhCN } from 'naive-ui'
import { useAuthStore } from './stores/auth'

const auth = useAuthStore()
</script>

<template>
  <n-config-provider :locale="zhCN" :date-locale="dateZhCN" style="height:100%">
    <n-dialog-provider>
      <n-notification-provider>
        <n-message-provider>
          <router-view />
        </n-message-provider>
      </n-notification-provider>
    </n-dialog-provider>
  </n-config-provider>
</template>
