<template>
  <div>
  <transition name="studio-fade">
    <div v-if="visible" class="studio-overlay" @click.self="onCancel">
      <div class="studio-dialog" v-loading="loading">
        <header class="studio-head">
          <div class="head-left">
            <div class="kicker">对象本体</div>
            <el-input
              v-model="form.name"
              class="name-input"
              placeholder="对象中文名"
            />
            <div class="head-meta">
              <code>{{ objectCode }}</code>
              <el-select v-model="form.domainId" size="mini" placeholder="业务域" style="width: 160px">
                <el-option
                  v-for="d in domainList"
                  :key="d.id"
                  :label="d.name"
                  :value="d.id"
                />
              </el-select>
              <span v-if="form.table" class="table-chip">{{ form.table }}</span>
            </div>
          </div>
          <div class="head-actions">
            <el-button type="danger" size="small" :disabled="loading || saving" @click="reanalyzeVisible = true">重新分析</el-button>
            <el-button size="small" @click="onCancel">取消</el-button>
            <el-button type="primary" size="small" :loading="saving" @click="onSave">保存</el-button>
          </div>
        </header>

        <div class="studio-body">
          <aside class="identity-pane">
            <section>
              <label>业务定义</label>
              <el-input
                v-model="form.businessDefinition"
                type="textarea"
                :rows="3"
                placeholder="一句话说明这个对象在业务里是什么"
              />
            </section>
            <section>
              <label>描述</label>
              <el-input
                v-model="form.description"
                type="textarea"
                :rows="3"
                placeholder="补充说明、口径或注意事项"
              />
            </section>
            <section>
              <label>同义词</label>
              <el-select
                v-model="form.synonyms"
                multiple
                filterable
                allow-create
                default-first-option
                placeholder="用户可能怎么叫它"
                style="width: 100%"
              />
            </section>
            <section class="grounding">
              <label>物理锚定</label>
              <div class="field">
                <span>Schema</span>
                <el-input v-model="form.schema" size="small" />
              </div>
              <div class="field">
                <span>主表</span>
                <el-input v-model="form.primaryTable" size="small" />
              </div>
              <div class="field">
                <span>主键列</span>
                <el-input v-model="form.pkColumn" size="small" />
              </div>
              <div class="field">
                <span>业务键列</span>
                <el-input v-model="form.bkColumn" size="small" />
              </div>
            </section>
            <section>
              <label>规则</label>
              <div class="field">
                <span>默认过滤</span>
                <el-input v-model="form.defaultFilter" size="small" placeholder="如 deleted = 0" />
              </div>
              <div class="field">
                <span>删除标记</span>
                <el-input v-model="form.deletedField" size="small" placeholder="字段" />
              </div>
              <div class="field">
                <span>删除值</span>
                <el-input v-model="form.deletedValue" size="small" placeholder="如 1" />
              </div>
            </section>

            <section v-if="relations.length">
              <label>关联关系 {{ relations.length }}</label>
              <div v-for="r in relations" :key="r.id" class="side-card">
                <div class="side-title">{{ r.label }}</div>
                <div class="side-sub">{{ r.fromCn }} → {{ r.toCn }}{{ r.cardinality ? " · " + r.cardinality : "" }}</div>
              </div>
            </section>
          </aside>

          <main class="prop-pane">
            <div class="prop-toolbar">
              <div class="prop-title">属性 <em>{{ filteredProps.length }}</em></div>
              <el-input
                v-model="keyword"
                size="small"
                clearable
                prefix-icon="el-icon-search"
                placeholder="搜索名称 / 列名"
                style="width: 220px"
              />
            </div>
            <div class="role-filters">
              <button
                v-for="r in roleFilters"
                :key="r.value"
                type="button"
                class="role-chip"
                :class="{ on: roleFilter === r.value, ['role-' + r.value]: true }"
                @click="roleFilter = roleFilter === r.value ? '' : r.value"
              >{{ r.label }}</button>
            </div>

            <div class="prop-scroll-wrap">
              <div ref="propList" class="prop-list" @wheel.stop>
                <article
                  v-for="p in filteredProps"
                  :key="p._key"
                  class="prop-card"
                  :class="{ open: p._open }"
                >
                  <div class="prop-row" @click="p._open = !p._open">
                    <span class="role-dot" :class="'role-' + p.role">{{ roleShort(p.role) }}</span>
                    <div class="prop-main">
                      <el-input
                        v-model="p.name"
                        size="small"
                        class="prop-name"
                        @click.native.stop
                      />
                      <div class="prop-phys">
                        <code>{{ p.column || "—" }}</code>
                        <span v-if="p.dataType" class="dtype">{{ p.dataType }}</span>
                        <span v-if="p.valueMappingText" class="enum-chip">枚举</span>
                      </div>
                    </div>
                    <el-select
                      v-model="p.role"
                      size="mini"
                      class="role-select"
                      @click.native.stop
                    >
                      <el-option
                        v-for="r in roleOptions"
                        :key="r.value"
                        :label="r.label"
                        :value="r.value"
                      />
                    </el-select>
                    <i :class="p._open ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="chevron" />
                  </div>
                  <div v-show="p._open" class="prop-extra" @click.stop>
                    <el-input
                      v-model="p.description"
                      type="textarea"
                      :rows="2"
                      placeholder="这个字段在业务上表示什么"
                    />
                    <div class="enum-block">
                      <span>枚举码值 valueMapping</span>
                      <el-input
                        v-model="p.valueMappingText"
                        type="textarea"
                        :rows="3"
                        placeholder="一行一个，如 BLUE=蓝色 或 0=待处理"
                      />
                    </div>
                    <div class="extra-grid">
                      <div>
                        <span>同义词</span>
                        <el-select
                          v-model="p.synonyms"
                          multiple
                          filterable
                          allow-create
                          default-first-option
                          size="small"
                          placeholder="别名"
                          style="width: 100%"
                        />
                      </div>
                      <div>
                        <span>可空</span>
                        <el-switch v-model="p.nullable" />
                      </div>
                      <div>
                        <span>长度</span>
                        <el-input v-model="p.length" size="small" />
                      </div>
                    </div>
                  </div>
                </article>
                <div v-if="!filteredProps.length" class="empty-props">没有匹配的属性</div>
              </div>
              <div class="prop-rail">
                <button type="button" title="回到顶部" @click="scrollProps('top')">
                  <i class="el-icon-upload2" />
                </button>
                <button type="button" title="向上滚动" @click="scrollProps('up')">
                  <i class="el-icon-arrow-up" />
                </button>
                <button type="button" title="向下滚动" @click="scrollProps('down')">
                  <i class="el-icon-arrow-down" />
                </button>
                <button type="button" title="到底部" @click="scrollProps('bottom')">
                  <i class="el-icon-download" />
                </button>
              </div>
            </div>
          </main>
        </div>
      </div>
    </div>
  </transition>

    <ObjectReanalyzeDialog
      :visible="reanalyzeVisible"
      :ds-id="dsId"
      :object-code="objectCode"
      :object-name="form.name"
      :table-name="form.primaryTable || form.table"
      :property-count="props.length"
      @close="reanalyzeVisible = false"
      @applied="onReanalyzed"
    />
  </div>
</template>

<script>
import { getOntologyObject, updateOntologyObject } from "../api";
import ObjectReanalyzeDialog from "./ObjectReanalyzeDialog";

const ROLE_OPTIONS = [
  { value: "IDENTIFIER", label: "标识" },
  { value: "BUSINESS_KEY", label: "业务键" },
  { value: "ATTRIBUTE", label: "属性" },
  { value: "DIMENSION", label: "维度" },
  { value: "MEASURE", label: "度量" },
  { value: "TIME", label: "时间" },
  { value: "STATUS", label: "状态" }
];

export default {
  name: "ObjectStudio",
  components: { ObjectReanalyzeDialog },
  props: {
    visible: { type: Boolean, default: false },
    dsId: { type: [String, Number], default: null },
    objectCode: { type: String, default: "" },
    domainList: { type: Array, default: () => [] },
    relations: { type: Array, default: () => [] }
  },
  data() {
    return {
      loading: false,
      saving: false,
      reanalyzeVisible: false,
      keyword: "",
      roleFilter: "",
      roleOptions: ROLE_OPTIONS,
      rawDoc: null,
      form: this.emptyForm(),
      props: []
    };
  },
  computed: {
    roleFilters() {
      const present = new Set(this.props.map(p => p.role).filter(Boolean));
      return ROLE_OPTIONS.filter(r => present.has(r.value));
    },
    filteredProps() {
      const kw = (this.keyword || "").trim().toLowerCase();
      return this.props.filter(p => {
        if (this.roleFilter && p.role !== this.roleFilter) return false;
        if (!kw) return true;
        return [p.name, p.column, p.id, p.description].some(v =>
          String(v || "").toLowerCase().includes(kw)
        );
      });
    }
  },
  watch: {
    visible(val) {
      if (val) this.load();
      else this.reanalyzeVisible = false;
    },
    objectCode() {
      if (this.visible) this.load();
    }
  },
  methods: {
    emptyForm() {
      return {
        name: "",
        domainId: "",
        description: "",
        businessDefinition: "",
        synonyms: [],
        schema: "",
        primaryTable: "",
        table: "",
        pkColumn: "",
        bkColumn: "",
        defaultFilter: "",
        deletedField: "",
        deletedValue: ""
      };
    },
    mappingToText(map) {
      if (!map || typeof map !== "object" || Array.isArray(map)) return "";
      return Object.keys(map).map(k => k + "=" + (map[k] == null ? "" : map[k])).join("\n");
    },
    textToMapping(text) {
      const out = {};
      String(text || "").split(/[\n;]+/).forEach(line => {
        const s = line.trim();
        if (!s) return;
        const m = s.match(/^([^=:：]+)[=:：](.*)$/);
        if (m) out[m[1].trim()] = (m[2] || "").trim();
      });
      return out;
    },
    roleShort(role) {
      return ({
        IDENTIFIER: "ID",
        BUSINESS_KEY: "键",
        ATTRIBUTE: "属",
        DIMENSION: "维",
        MEASURE: "量",
        TIME: "时",
        STATUS: "态"
      })[role] || "·";
    },
    async load() {
      if (!this.dsId || !this.objectCode) return;
      this.loading = true;
      this.keyword = "";
      this.roleFilter = "";
      try {
        const res = await getOntologyObject({ dsId: this.dsId, objectCode: this.objectCode });
        const data = res && res.data;
        const doc = (data && data.objectJson) || {};
        this.applyDoc(doc);
      } catch (e) {
        this.$message.error("加载对象详情失败");
        console.error(e);
      } finally {
        this.loading = false;
      }
    },
    applyDoc(doc) {
      this.rawDoc = JSON.parse(JSON.stringify(doc || {}));
      const obj = (doc && doc.object) || {};
      const semantic = obj.semantic || {};
      const grounding = obj.grounding || {};
      const rules = obj.rules || {};
      this.form = {
        name: obj.name || "",
        domainId: obj.domainId || "",
        description: obj.description || "",
        businessDefinition: semantic.businessDefinition || "",
        synonyms: [...(semantic.synonyms || [])],
        schema: grounding.schema || "",
        primaryTable: grounding.primaryTable || obj.table || "",
        table: obj.table || grounding.primaryTable || "",
        pkColumn: (grounding.primaryKey && grounding.primaryKey.column) || "",
        bkColumn: (grounding.businessKey && grounding.businessKey.column) || "",
        defaultFilter: rules.defaultFilter || "",
        deletedField: rules.deletedField || "",
        deletedValue: rules.deletedValue || ""
      };
      this.props = (obj.properties || []).map((p, i) => ({
        _key: p.id || ("p_" + i),
        _open: false,
        id: p.id,
        name: p.name || "",
        role: p.role || "ATTRIBUTE",
        description: (p.semantic && p.semantic.description) || "",
        synonyms: [...((p.semantic && p.semantic.synonyms) || [])],
        column: (p.physical && p.physical.column) || "",
        dataType: (p.physical && p.physical.dataType) || "",
        nullable: p.physical ? !!p.physical.nullable : true,
        length: p.physical && p.physical.length != null ? String(p.physical.length) : "",
        valueMappingText: this.mappingToText(p.valueMapping),
        raw: p
      }));
    },
    onReanalyzed(objectJson) {
      this.reanalyzeVisible = false;
      if (objectJson) {
        this.applyDoc(objectJson);
      } else {
        this.load();
      }
      this.$emit("saved");
    },
    buildPayload() {
      const doc = this.rawDoc ? JSON.parse(JSON.stringify(this.rawDoc)) : { ontologyVersion: "1.0" };
      if (!doc.object) doc.object = {};
      const obj = doc.object;
      obj.id = this.objectCode;
      obj.type = "Object";
      obj.name = this.form.name;
      obj.domainId = this.form.domainId;
      obj.description = this.form.description;
      obj.table = this.form.primaryTable;
      obj.semantic = obj.semantic || {};
      obj.semantic.businessDefinition = this.form.businessDefinition;
      obj.semantic.synonyms = this.form.synonyms;
      obj.grounding = obj.grounding || {};
      obj.grounding.schema = this.form.schema;
      obj.grounding.primaryTable = this.form.primaryTable;
      obj.grounding.primaryKey = obj.grounding.primaryKey || { property: "id", column: this.form.pkColumn };
      obj.grounding.primaryKey.column = this.form.pkColumn;
      obj.grounding.businessKey = obj.grounding.businessKey || { property: "business_key", column: this.form.bkColumn };
      obj.grounding.businessKey.column = this.form.bkColumn;
      obj.rules = obj.rules || {};
      obj.rules.defaultFilter = this.form.defaultFilter;
      obj.rules.deletedField = this.form.deletedField;
      obj.rules.deletedValue = this.form.deletedValue;
      const byId = {};
      (obj.properties || []).forEach(p => { if (p && p.id) byId[p.id] = p; });
      obj.properties = this.props.map(p => {
        const raw = byId[p.id] ? JSON.parse(JSON.stringify(byId[p.id])) : { id: p.id };
        raw.id = p.id;
        raw.name = p.name;
        raw.role = p.role;
        raw.semantic = raw.semantic || {};
        raw.semantic.description = p.description;
        raw.semantic.synonyms = p.synonyms;
        raw.physical = raw.physical || {};
        raw.physical.table = this.form.primaryTable || raw.physical.table;
        raw.physical.column = p.column;
        raw.physical.dataType = p.dataType;
        raw.physical.nullable = p.nullable;
        raw.physical.length = p.length === "" ? null : (Number(p.length) || p.length);
        const mapping = this.textToMapping(p.valueMappingText);
        if (Object.keys(mapping).length) {
          raw.valueMapping = mapping;
        } else {
          delete raw.valueMapping;
        }
        return raw;
      });
      doc.object = obj;
      if (!doc.relations) doc.relations = [];
      if (!doc.actions) doc.actions = [];
      if (!doc.ontologyVersion) doc.ontologyVersion = "1.0";
      return doc;
    },
    async onSave() {
      if (!this.form.name) {
        this.$message.warning("请填写对象中文名");
        return;
      }
      this.saving = true;
      try {
        const res = await updateOntologyObject({
          dsId: this.dsId,
          objectCode: this.objectCode,
          objectJson: this.buildPayload()
        });
        if (res && res.code === 200) {
          this.$message.success("已保存");
          this.$emit("saved");
          this.$emit("close");
        }
      } catch (e) {
        this.$message.error("保存失败");
      } finally {
        this.saving = false;
      }
    },
    scrollProps(dir) {
      const el = this.$refs.propList;
      if (!el) return;
      const step = Math.max(180, Math.floor(el.clientHeight * 0.75));
      if (dir === "top") {
        el.scrollTo({ top: 0, behavior: "smooth" });
      } else if (dir === "bottom") {
        el.scrollTo({ top: el.scrollHeight, behavior: "smooth" });
      } else if (dir === "up") {
        el.scrollBy({ top: -step, behavior: "smooth" });
      } else {
        el.scrollBy({ top: step, behavior: "smooth" });
      }
    },
    onCancel() {
      if (this.reanalyzeVisible) return;
      this.$emit("close");
    }
  }
};
</script>

<style scoped lang="scss">
.studio-overlay {
  position: fixed;
  inset: 0;
  z-index: 3000;
  background: rgba(17, 24, 39, 0.28);
  display: flex;
  align-items: center;
  justify-content: center;
  backdrop-filter: blur(4px);
}

.studio-dialog {
  width: 85vw;
  height: 85vh;
  max-width: 1440px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 24px 80px rgba(15, 23, 42, 0.18);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.studio-head {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 22px 28px 16px;
  border-bottom: 1px solid #f0f0f0;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.kicker {
  font-size: 11px;
  letter-spacing: 1.4px;
  color: #9aa3af;
  text-transform: uppercase;
  margin-bottom: 4px;
}

.name-input {
  width: 360px;
  ::v-deep .el-input__inner {
    border: none;
    padding: 0;
    font-size: 22px;
    font-weight: 600;
    height: 36px;
    line-height: 36px;
    color: #111827;
  }
}

.head-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  code {
    font-size: 12px;
    color: #6b7280;
    background: #f3f4f6;
    padding: 2px 8px;
    border-radius: 4px;
  }
}

.table-chip {
  font-size: 12px;
  color: #2563eb;
  font-family: "SF Mono", Monaco, monospace;
}

.studio-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: grid;
  grid-template-columns: 300px 1fr;
}

.identity-pane {
  min-height: 0;
  border-right: 1px solid #f0f0f0;
  overflow-x: hidden;
  overflow-y: auto;
  padding: 20px 22px;
  background: #fcfcfd;
  section { margin-bottom: 18px; }
  label {
    display: block;
    font-size: 11px;
    color: #9aa3af;
    letter-spacing: 0.6px;
    margin-bottom: 8px;
  }
}

.field {
  display: grid;
  grid-template-columns: 72px 1fr;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  span { font-size: 12px; color: #6b7280; }
}

.side-card {
  padding: 8px 0;
  border-bottom: 1px solid #f3f4f6;
}
.side-title { font-size: 13px; color: #111827; }
.side-sub { font-size: 11px; color: #9aa3af; margin-top: 2px; }

.prop-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
  padding: 16px 22px 20px;
}

.prop-toolbar {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.prop-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
  em {
    font-style: normal;
    color: #9aa3af;
    font-weight: 500;
    margin-left: 4px;
  }
}

.role-filters {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.role-chip {
  border: 1px solid #e5e7eb;
  background: #fff;
  border-radius: 999px;
  padding: 2px 10px;
  font-size: 11px;
  color: #6b7280;
  cursor: pointer;
  &.on { color: #111827; border-color: #111827; }
}

.prop-scroll-wrap {
  flex: 1;
  min-height: 0;
  position: relative;
  display: flex;
}

.prop-list {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  padding-right: 48px;
  -webkit-overflow-scrolling: touch;
}

.prop-rail {
  position: absolute;
  right: 4px;
  top: 50%;
  transform: translateY(-50%);
  display: flex;
  flex-direction: column;
  gap: 6px;
  z-index: 2;
  button {
    width: 32px;
    height: 32px;
    border: 1px solid #e5e7eb;
    background: #fff;
    border-radius: 8px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
    cursor: pointer;
    color: #6b7280;
    &:hover {
      color: #111827;
      border-color: #111827;
    }
  }
}

.prop-card {
  border-bottom: 1px solid #f3f4f6;
  &.open { background: #fafafa; border-radius: 10px; margin-bottom: 8px; border: 1px solid #f0f0f0; }
}

.prop-row {
  display: grid;
  grid-template-columns: 36px 1fr 110px 20px;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  cursor: pointer;
}

.role-dot {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 600;
  color: #374151;
  background: #f3f4f6;
  &.role-IDENTIFIER { background: #111827; color: #fff; }
  &.role-BUSINESS_KEY { background: #dbeafe; color: #1d4ed8; }
  &.role-DIMENSION { background: #f3e8ff; color: #7c3aed; }
  &.role-MEASURE { background: #ffedd5; color: #c2410c; }
  &.role-TIME { background: #e0f2fe; color: #0369a1; }
  &.role-STATUS { background: #dcfce7; color: #15803d; }
}

.prop-name {
  ::v-deep .el-input__inner {
    border: none;
    background: transparent;
    padding-left: 0;
    font-weight: 500;
    height: 28px;
  }
}

.prop-phys {
  margin-top: 2px;
  code { font-size: 11px; color: #6b7280; }
  .dtype { margin-left: 8px; font-size: 11px; color: #9aa3af; }
  .enum-chip {
    margin-left: 8px;
    font-size: 10px;
    color: #64748b;
    border: 1px solid #e5e7eb;
    border-radius: 999px;
    padding: 0 6px;
    line-height: 16px;
  }
}
.enum-block {
  margin-top: 10px;
  span { display: block; font-size: 11px; color: #9aa3af; margin-bottom: 4px; }
}

.chevron { color: #c4c4c4; font-size: 12px; }

.prop-extra {
  padding: 0 12px 14px 54px;
}

.extra-grid {
  display: grid;
  grid-template-columns: 1fr 80px 100px;
  gap: 12px;
  margin-top: 10px;
  span { display: block; font-size: 11px; color: #9aa3af; margin-bottom: 4px; }
}

.empty-props {
  text-align: center;
  color: #c4c4c4;
  padding: 48px 0;
  font-size: 13px;
}

.studio-fade-enter-active, .studio-fade-leave-active { transition: opacity 0.18s ease; }
.studio-fade-enter, .studio-fade-leave-to { opacity: 0; }
</style>
