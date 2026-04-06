<!-- 部门树组件（Vue2 版） -->
<template>
  <div class="department-tree">
    <div class="search-tree">
      <el-input
        v-model="treeSearchKeyword"
        placeholder="搜索部门"
        prefix-icon="el-icon-search"
        size="small"
        clearable
      />
    </div>
    <el-tree
      v-loading="treeLoading"
      :data="filteredDirectoryTree"
      node-key="id"
      :props="{ children: 'children', label: 'orgName' }"
      default-expand-all
      :expand-on-click-node="false"
      highlight-current
      @node-click="handleNodeClick"
    />
  </div>
</template>

<script>
import { getOrgTreeApi } from "../api";

function filterTree(nodes, keyword) {
  return nodes.reduce((acc, node) => {
    const copy = Object.assign({}, node);
    if (copy.children && copy.children.length) {
      copy.children = filterTree(copy.children, keyword);
    }
    if ((copy.orgName || "").includes(keyword) || (copy.children && copy.children.length)) {
      acc.push(copy);
    }
    return acc;
  }, []);
}

export default {
  name: "DepartmentTree",
  data() {
    return {
      treeLoading: false,
      treeSearchKeyword: "",
      directoryTree: []
    };
  },
  computed: {
    filteredDirectoryTree() {
      if (!this.treeSearchKeyword) return this.directoryTree;
      return filterTree(JSON.parse(JSON.stringify(this.directoryTree)), this.treeSearchKeyword);
    }
  },
  created() {
    this.fetchData();
  },
  methods: {
    async fetchData() {
      this.treeLoading = true;
      try {
        const res = await getOrgTreeApi();
        if (res && res.code === 200) {
          this.directoryTree = res.data || [];
        }
      } catch (e) {
        console.error("获取部门列表失败", e);
        this.$message.error("获取部门列表失败");
      } finally {
        this.treeLoading = false;
      }
    },
    handleNodeClick(data) {
      this.$emit("nodeChange", data);
    }
  }
};
</script>

<style scoped>
.department-tree { display: flex; flex-direction: column; height: 100%; }
.search-tree { margin-bottom: 10px; }
</style>
