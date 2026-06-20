<template>
  <a-config-provider :locale="locale" component-config="{ size: 'default', theme: 'dark' }">
    <router-view />
  </a-config-provider>
</template>

<script setup>
import zhCN from '@arco-design/web-vue/es/locale/lang/zh-cn'

const locale = zhCN
</script>
