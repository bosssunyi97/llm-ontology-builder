<template>
  <el-dialog
    :visible.sync="open"
    :title="title"
    custom-class="scope-picker-dialog"
    width="880px"
    top="8vh"
    append-to-body
    :close-on-click-modal="false"
    @closed="$emit('closed')"
  >
    <div v-loading="loading" class="picker">
      <aside class="ns-pane">
        <div class="pane-head">
          <span>{{ namespaceLabel }}</span>
          <button type="button" class="text-btn" @click="toggleAllNs">
            {{ allNsChecked ? "取消全选" : "全选" }}
          </button>
        </div>
        <el-input
          v-model="nsKeyword"
          size="small"
          clearable
          prefix-icon="el-icon-search"
          :placeholder="'搜索' + namespaceLabel"
        />
        <div class="ns-list" @wheel.stop>
          <label
            v-for="ns in filteredNamespaces"
            :key="ns.name"
            class="ns-item"
            :class="{ on: checkedNs[ns.name] }"
          >
            <el-checkbox
              :value="!!checkedNs[ns.name]"
              @change="val => toggleNs(ns.name, val)"
            />
            <span class="ns-name">{{ ns.name }}</span>
            <em v-if="ns.current" class="ns-tag">当前</em>
            <span v-if="ns.tableCount" class="ns-count">{{ ns.tableCount }}</span>
          </label>
          <div v-if="!filteredNamespaces.length" class="empty">没有匹配的{{ namespaceLabel }}</div>
        </div>
      </aside>

      <section class="table-pane">
        <div class="pane-head">
          <span>数据表</span>
          <div class="head-actions">
            <button type="button" class="text-btn" @click="setAllCollapsed(false)">全部展开</button>
            <button type="button" class="text-btn" @click="setAllCollapsed(true)">全部折叠</button>
            <button type="button" class="text-btn" @click="selectVisible(true)">全选当前</button>
            <button type="button" class="text-btn" @click="selectVisible(false)">清空当前</button>
          </div>
        </div>
        <el-input
          v-model="tableKeyword"
          size="small"
          clearable
          prefix-icon="el-icon-search"
          placeholder="搜索表名或注释"
        />
        <div v-loading="tablesLoading" class="table-list" @wheel.stop>
          <div
            v-for="group in tableGroups"
            :key="group.name"
            class="table-group"
            :class="{ collapsed: isCollapsed(group.name) }"
          >
            <div class="group-head" @click="toggleCollapsed(group.name)">
              <i class="group-caret" :class="isCollapsed(group.name) ? 'el-icon-arrow-right' : 'el-icon-arrow-down'" />
              <el-checkbox
                :value="group.allChecked"
                :indeterminate="group.someChecked && !group.allChecked"
                @click.native.stop
                @change="val => selectGroup(group, val)"
              />
              <span class="group-name">{{ group.name }}</span>
              <em v-if="group.current" class="ns-tag">当前</em>
              <span class="group-count">{{ group.selected }}/{{ group.total }}</span>
            </div>
            <div v-show="!isCollapsed(group.name)" class="group-body">
              <label
                v-for="t in group.tables"
                :key="tableKey(t)"
                class="table-item"
                :class="{ on: checkedTables[tableKey(t)] }"
              >
                <el-checkbox
                  :value="!!checkedTables[tableKey(t)]"
                  @change="val => toggleTable(t, val)"
                />
                <div class="table-main">
                  <div class="table-name">{{ t.tableName }}</div>
                  <div v-if="t.tableComment" class="table-sub">{{ t.tableComment }}</div>
                </div>
              </label>
              <div v-if="!group.tables.length" class="group-empty">没有匹配的表</div>
            </div>
          </div>
          <div v-if="!tableGroups.length" class="empty">
            {{ checkedNsList.length ? "没有匹配的表" : "请先在左侧选择" + namespaceLabel }}
          </div>
        </div>
      </section>
    </div>

    <div slot="footer" class="picker-footer">
      <div v-if="enableMaterials" class="material-row">
        <el-upload
          class="file-upload"
          :show-file-list="false"
          :disabled="materialsLocked"
          :http-request="onUpload"
          accept=".java,.ts,.js,.json,.yml,.yaml,.md,.txt,.xml,.sql,.properties"
        >
          <el-button
            size="mini"
            icon="el-icon-upload2"
            :loading="materialsBusy"
            :disabled="materialsLocked"
          >上传文件</el-button>
        </el-upload>
        <span class="file-hint">可选：代码 / Markdown / 文本，最多 {{ maxMaterials }} 个，单个 2MB，将与勾选表一起分析</span>
        <el-tag
          v-for="f in materials"
          :key="f.id"
          size="mini"
          :closable="!materialsBusy"
          :disable-transitions="true"
          @close="$emit('remove-material', f)"
        >{{ f.fileName }}</el-tag>
      </div>
      <div class="footer-actions">
        <span class="footer-meta">已选 {{ checkedNsList.length }} 个{{ namespaceLabel }} · {{ selectedTableCount }} 张表</span>
        <div>
          <el-button @click="open = false">取消</el-button>
          <el-button type="primary" :disabled="selectedTableCount === 0" @click="confirm">
            {{ confirmText }}
          </el-button>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script>
export default {
  name: "ScopePickerDialog",
  props: {
    visible: { type: Boolean, default: false },
    title: { type: String, default: "选择范围" },
    confirmText: { type: String, default: "确定" },
    namespaceLabel: { type: String, default: "数据库" },
    namespaces: { type: Array, default: () => [] },
    tables: { type: Array, default: () => [] },
    loading: { type: Boolean, default: false },
    tablesLoading: { type: Boolean, default: false },
    defaultSelectAll: { type: Boolean, default: true },
    defaultCheckAllNamespaces: { type: Boolean, default: false },
    enableMaterials: { type: Boolean, default: false },
    materials: { type: Array, default: () => [] },
    materialsBusy: { type: Boolean, default: false },
    maxMaterials: { type: Number, default: 5 }
  },
  data() {
    return {
      nsKeyword: "",
      tableKeyword: "",
      checkedNs: {},
      checkedTables: {},
      collapsedNs: {},
      primed: false
    };
  },
  computed: {
    open: {
      get() { return this.visible; },
      set(val) { this.$emit("update:visible", val); }
    },
    filteredNamespaces() {
      const kw = (this.nsKeyword || "").trim().toLowerCase();
      return this.namespaces.filter(ns => !kw || String(ns.name || "").toLowerCase().includes(kw));
    },
    checkedNsList() {
      const seen = new Set();
      const names = [];
      this.namespaces.forEach(ns => {
        if (this.checkedNs[ns.name] && !seen.has(ns.name)) {
          seen.add(ns.name);
          names.push(ns.name);
        }
      });
      Object.keys(this.checkedNs).forEach(k => {
        if (this.checkedNs[k] && !seen.has(k)) {
          seen.add(k);
          names.push(k);
        }
      });
      return names;
    },
    allNsChecked() {
      return this.namespaces.length > 0 && this.namespaces.every(ns => this.checkedNs[ns.name]);
    },
    scopedTables() {
      const ns = new Set(this.checkedNsList.map(n => n.toLowerCase()));
      if (!ns.size) return [];
      return this.tables.filter(t => ns.has(String(t.tableSchema || "").toLowerCase()));
    },
    tableGroups() {
      const kw = (this.tableKeyword || "").trim().toLowerCase();
      const currentSet = new Set(
        this.namespaces.filter(n => n.current).map(n => String(n.name || "").toLowerCase())
      );
      const buckets = {};
      this.checkedNsList.forEach(name => {
        buckets[name] = [];
      });
      this.scopedTables.forEach(t => {
        if (kw) {
          const hit = [t.tableName, t.tableComment, t.resourceName, t.tableSchema]
            .some(v => String(v || "").toLowerCase().includes(kw));
          if (!hit) return;
        }
        const key = this.resolveNsName(t.tableSchema);
        if (!buckets[key]) buckets[key] = [];
        buckets[key].push(t);
      });
      return this.checkedNsList
        .map(name => {
          const tables = buckets[name] || [];
          if (kw && !tables.length) return null;
          const selected = tables.filter(t => this.checkedTables[this.tableKey(t)]).length;
          return {
            name,
            current: currentSet.has(String(name).toLowerCase()),
            tables,
            selected,
            total: tables.length,
            allChecked: tables.length > 0 && selected === tables.length,
            someChecked: selected > 0
          };
        })
        .filter(Boolean);
    },
    selectedTableCount() {
      return Object.keys(this.checkedTables).filter(k => this.checkedTables[k]).length;
    },
    materialsLocked() {
      return this.materialsBusy || (this.materials || []).length >= this.maxMaterials;
    }
  },
  watch: {
    visible(val) {
      if (val) this.bootstrap();
    },
    namespaces: {
      deep: true,
      handler() {
        if (this.visible) this.ensureDefaultNs();
      }
    },
    tables: {
      deep: true,
      handler() {
        if (this.visible && this.defaultSelectAll) this.selectNewTables();
      }
    }
  },
  methods: {
    tableKey(t) {
      return (t.tableSchema || "") + "|" + (t.tableName || "");
    },
    resolveNsName(schema) {
      const lower = String(schema || "").toLowerCase();
      return this.checkedNsList.find(n => String(n).toLowerCase() === lower) || schema || "";
    },
    isCollapsed(name) {
      return !!this.collapsedNs[name];
    },
    toggleCollapsed(name) {
      this.$set(this.collapsedNs, name, !this.collapsedNs[name]);
    },
    setAllCollapsed(val) {
      this.tableGroups.forEach(g => this.$set(this.collapsedNs, g.name, val));
    },
    collapseExtraGroups() {
      const list = this.checkedNsList;
      if (list.length <= 1) return;
      const current = this.namespaces.find(n => n.current);
      const keep = current && this.checkedNs[current.name] ? current.name : list[0];
      list.forEach(name => {
        if (name !== keep) this.$set(this.collapsedNs, name, true);
      });
    },
    bootstrap() {
      this.nsKeyword = "";
      this.tableKeyword = "";
      this.checkedNs = {};
      this.checkedTables = {};
      this.collapsedNs = {};
      this.primed = false;
      this.$nextTick(() => {
        this.ensureDefaultNs();
        if (this.defaultSelectAll) this.selectNewTables();
        this.collapseExtraGroups();
      });
    },
    ensureDefaultNs() {
      if (this.primed || !this.namespaces.length) return;
      const current = this.namespaces.find(n => n.current);
      if (this.defaultCheckAllNamespaces) {
        this.namespaces.forEach(n => this.$set(this.checkedNs, n.name, true));
      } else if (current) {
        this.$set(this.checkedNs, current.name, true);
      } else {
        this.$set(this.checkedNs, this.namespaces[0].name, true);
      }
      this.primed = true;
      this.emitNs();
    },
    selectNewTables() {
      this.scopedTables.forEach(t => {
        const key = this.tableKey(t);
        if (this.checkedTables[key] == null) this.$set(this.checkedTables, key, true);
      });
    },
    toggleNs(name, val) {
      this.$set(this.checkedNs, name, !!val);
      if (!val) {
        Object.keys(this.checkedTables).forEach(key => {
          if (key.toLowerCase().startsWith(name.toLowerCase() + "|")) {
            this.$set(this.checkedTables, key, false);
          }
        });
      } else if (this.defaultSelectAll) {
        this.$set(this.collapsedNs, name, false);
        this.selectNewTables();
      }
      this.emitNs();
    },
    toggleAllNs() {
      const next = !this.allNsChecked;
      this.namespaces.forEach(n => this.$set(this.checkedNs, n.name, next));
      if (!next) this.checkedTables = {};
      else if (this.defaultSelectAll) this.selectNewTables();
      this.emitNs();
    },
    toggleTable(t, val) {
      this.$set(this.checkedTables, this.tableKey(t), !!val);
    },
    selectGroup(group, val) {
      (group.tables || []).forEach(t => this.$set(this.checkedTables, this.tableKey(t), val));
    },
    selectVisible(val) {
      this.tableGroups.forEach(g => {
        g.tables.forEach(t => this.$set(this.checkedTables, this.tableKey(t), val));
      });
    },
    onUpload(option) {
      this.$emit("upload-material", option);
    },
    emitNs() {
      this.$emit("namespaces-change", this.checkedNsList.slice());
    },
    confirm() {
      const tables = this.tables.filter(t => this.checkedTables[this.tableKey(t)]);
      if (!tables.length) {
        this.$message.warning("请至少选择一张表");
        return;
      }
      const schemas = [...new Set(tables.map(t => t.tableSchema).filter(Boolean))];
      this.$emit("confirm", {
        schemas,
        tables: tables.map(t => ({ tableSchema: t.tableSchema, tableName: t.tableName }))
      });
      this.open = false;
    }
  }
};
</script>

<style scoped lang="scss">
.picker {
  display: grid;
  grid-template-columns: 240px 1fr;
  grid-template-rows: minmax(0, 1fr);
  height: 100%;
  min-height: 0;
  border: 1px solid #eee;
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
}

.ns-pane,
.table-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  height: 100%;
  overflow: hidden;
  padding: 14px 14px 10px;
}

.ns-pane {
  border-right: 1px solid #f0f0f0;
  background: #fcfcfd;
}

.pane-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 12px;
  color: #8f959e;
  letter-spacing: 0.4px;
}

.head-actions {
  display: flex;
  gap: 10px;
}

.text-btn {
  border: none;
  background: none;
  padding: 0;
  font-size: 12px;
  color: #646a73;
  cursor: pointer;
  &:hover { color: #1f2329; }
}

.ns-list,
.table-list {
  flex: 1 1 auto;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  margin-top: 10px;
  -webkit-overflow-scrolling: touch;
  overscroll-behavior: contain;
}

.table-list.el-loading-parent--hidden {
  overflow-y: auto !important;
}

.table-group + .table-group {
  margin-top: 8px;
}

.group-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 8px;
  border-radius: 8px;
  background: #f7f8fa;
  cursor: pointer;
  user-select: none;
  &:hover { background: #f0f1f3; }
}

.group-caret {
  width: 12px;
  font-size: 12px;
  color: #c0c4cc;
}

.group-name {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: #646a73;
  word-break: break-all;
}

.group-count {
  font-size: 11px;
  color: #c0c4cc;
  flex-shrink: 0;
}

.group-body {
  padding: 4px 0 2px 8px;
}

.group-empty {
  font-size: 12px;
  color: #c0c4cc;
  padding: 10px 8px 8px 28px;
}

.ns-item,
.table-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 8px;
  border-radius: 8px;
  cursor: pointer;
  &.on { background: rgba(51, 112, 255, 0.06); }
  &:hover { background: #f5f6f8; }
}

.ns-name {
  flex: 1;
  font-size: 13px;
  color: #1f2329;
  word-break: break-all;
}

.ns-tag {
  font-style: normal;
  font-size: 10px;
  color: #8f959e;
  border: 1px solid #ececec;
  border-radius: 999px;
  padding: 0 6px;
  line-height: 18px;
}

.ns-count {
  font-size: 11px;
  color: #c0c4cc;
}

.table-main { min-width: 0; }
.table-name {
  font-size: 13px;
  color: #1f2329;
}
.table-sub {
  margin-top: 2px;
  font-size: 11px;
  color: #8f959e;
}

.empty {
  text-align: center;
  color: #c0c4cc;
  font-size: 12px;
  padding: 36px 0;
}

.picker-footer {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.material-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px dashed #ececec;
  border-radius: 10px;
  background: #fcfcfd;
}

.file-upload {
  display: inline-block;
}

.file-hint {
  font-size: 11px;
  color: #c0c4cc;
}

.footer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.footer-meta {
  font-size: 12px;
  color: #8f959e;
}
</style>

<style lang="scss">
.scope-picker-dialog {
  border-radius: 16px;
  display: flex;
  flex-direction: column;
  max-height: 86vh;
  margin-bottom: 0;
  overflow: hidden;
  box-shadow: 0 16px 48px rgba(15, 23, 42, 0.08);
  .el-dialog__header {
    flex-shrink: 0;
    padding: 18px 22px 8px;
  }
  .el-dialog__title {
    font-size: 16px;
    font-weight: 600;
    color: #1f2329;
  }
  .el-dialog__body {
    flex: 1 1 auto;
    height: 56vh;
    min-height: 360px;
    overflow: hidden;
    padding: 8px 22px 6px;
  }
  .el-dialog__footer {
    flex-shrink: 0;
    padding: 10px 22px 18px;
  }
}
</style>
