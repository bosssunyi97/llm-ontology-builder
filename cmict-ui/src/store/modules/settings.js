import defaultSettings from '@/settings'
import { useDynamicTitle } from '@/utils/dynamicTitle'

const { sideTheme, showSettings, navType, tagsView, tagsIcon, fixedHeader, sidebarLogo, dynamicTitle, footerVisible, footerContent } = defaultSettings

const SIDEBAR_UI_VERSION = 2

function readLayoutSetting() {
  let stored = {}
  try {
    stored = JSON.parse(localStorage.getItem('layout-setting')) || {}
  } catch (e) {
    stored = {}
  }
  if (typeof stored !== 'object' || stored === null || Array.isArray(stored)) {
    stored = {}
  }
  // 旧版把暗色当默认且选中态是大块实色，升级后统一回到浅色；用户仍可再手动开暗色
  if (stored.sidebarUi !== SIDEBAR_UI_VERSION) {
    stored.sideTheme = 'theme-light'
    stored.sidebarUi = SIDEBAR_UI_VERSION
    try {
      localStorage.setItem('layout-setting', JSON.stringify(stored))
    } catch (e) { /* ignore quota / private mode */ }
  }
  return stored
}

const storageSetting = readLayoutSetting()
const state = {
  title: '',
  theme: storageSetting.theme || '#3370FF',
  sideTheme: storageSetting.sideTheme || sideTheme,
  showSettings: showSettings,
  navType: storageSetting.navType === undefined ? navType : storageSetting.navType,
  tagsView: storageSetting.tagsView === undefined ? tagsView : storageSetting.tagsView,
  tagsIcon: storageSetting.tagsIcon === undefined ? tagsIcon : storageSetting.tagsIcon,
  fixedHeader: storageSetting.fixedHeader === undefined ? fixedHeader : storageSetting.fixedHeader,
  sidebarLogo: storageSetting.sidebarLogo === undefined ? sidebarLogo : storageSetting.sidebarLogo,
  dynamicTitle: storageSetting.dynamicTitle === undefined ? dynamicTitle : storageSetting.dynamicTitle,
  footerVisible: storageSetting.footerVisible === undefined ? footerVisible : storageSetting.footerVisible,
  footerContent: footerContent
}
const mutations = {
  CHANGE_SETTING: (state, { key, value }) => {
    if (state.hasOwnProperty(key)) {
      state[key] = value
    }
  },
  SET_TITLE: (state, title) => {
    state.title = title
  }
}

const actions = {
  // 修改布局设置
  changeSetting({ commit }, data) {
    commit('CHANGE_SETTING', data)
  },
  // 设置网页标题
  setTitle({ commit }, title) {
    commit('SET_TITLE', title)
    useDynamicTitle()
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}

