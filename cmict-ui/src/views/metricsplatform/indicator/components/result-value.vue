<!-- 结果值展示（占位，Vue2 可编译版本） -->
<template>
  <div class="app-container">
    <el-empty description="结果值展示组件待接入接口" />
  </div>
</template>

<script>
export default {
  name: "IndicatorResultValue",
  props: {
    id: {
      type: [String, Number],
      default: ""
    }
  }
};
</script>
