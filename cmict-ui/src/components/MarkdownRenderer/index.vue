<template>
  <div class="markdown-renderer" v-html="compiledHtml" />
</template>

<script>
import MarkdownIt from "markdown-it";
import DOMPurify from "dompurify";

const md = new MarkdownIt({
  html: false,
  linkify: true,
  typographer: true,
  breaks: true
});

export default {
  name: "MarkdownRenderer",
  props: {
    text: {
      type: String,
      default: ""
    }
  },
  computed: {
    compiledHtml() {
      const normalized = this.normalizeMarkdown(this.text || "");
      const rawHtml = md.render(normalized);
      return DOMPurify.sanitize(rawHtml, {
        USE_PROFILES: { html: true }
      });
    }
  },
  methods: {
    normalizeMarkdown(source) {
      if (!source) return "";
      return source.replace(/```([^\n`]*)\n([\s\S]*?)```/g, (match, info, code) => {
        const lang = (info || "").trim();
        if (!lang) {
          return `\`\`\`\n${code}\`\`\``;
        }
        if (/^[a-zA-Z0-9_+-]{1,30}$/.test(lang)) {
          return `\`\`\`${lang}\n${code}\`\`\``;
        }
        return `\`\`\`\n${lang}\n${code}\`\`\``;
      });
    }
  }
};
</script>

<style scoped lang="scss">
.markdown-renderer {
  line-height: 1.75;
  word-break: break-word;
}

.markdown-renderer ::v-deep p,
.markdown-renderer ::v-deep ul,
.markdown-renderer ::v-deep ol,
.markdown-renderer ::v-deep pre,
.markdown-renderer ::v-deep blockquote,
.markdown-renderer ::v-deep table {
  margin: 8px 0;
}

.markdown-renderer ::v-deep ul,
.markdown-renderer ::v-deep ol {
  padding-left: 20px;
}

.markdown-renderer ::v-deep li + li {
  margin-top: 4px;
}

.markdown-renderer ::v-deep pre {
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 8px;
  padding: 10px;
  overflow-x: auto;
}

.markdown-renderer ::v-deep code {
  background: #f2f6fc;
  color: #606266;
  border-radius: 4px;
  padding: 1px 4px;
}

.markdown-renderer ::v-deep pre code {
  background: transparent;
  color: inherit;
  padding: 0;
}

.markdown-renderer ::v-deep table {
  width: 100%;
  border-collapse: collapse;
}

.markdown-renderer ::v-deep th,
.markdown-renderer ::v-deep td {
  border: 1px solid #e5e7eb;
  padding: 6px 8px;
  text-align: left;
}

.markdown-renderer ::v-deep blockquote {
  margin: 8px 0;
  padding: 6px 12px;
  border-left: 3px solid #dbeafe;
  background: #f8fbff;
  color: #4b5563;
}
</style>
