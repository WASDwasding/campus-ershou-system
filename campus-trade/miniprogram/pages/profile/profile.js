const api = require('../../utils/api')
const session = require('../../utils/session')
const course = require('../../utils/course')
const socket = require('../../utils/socket')
const { showError } = require('../../utils/request')
const { labelOf } = require('../../utils/format')

Page({
  data: { user: null, stats: {}, courseMode: '', courseLabel: '' },
  onShow() {
    if (!course.ensure()) return
    const mode = course.get()
    this.setData({
      courseMode: mode,
      courseLabel: mode === 'course2' ? '课程2 · 纸质书' : '课程1 · 闲置交易'
    })
    api.ensureMeta().catch(() => {})
    api.me().then((user) => {
      session.setSession(session.token(), user)
      const dorm = user.dormBuilding || {}
      const college = user.college || ''
      const dormName = dorm.name || ''
      const verifyLabel = labelOf('verifyStatus', user.verifyStatus)
      this.setData({
        user: Object.assign({}, user, {
          college,
          nickname0: (user.nickname || '同').slice(0, 1),
          verifyLabel: verifyLabel && verifyLabel !== '未知' ? verifyLabel : (user.verifyStatus || ''),
          dormName,
          campusLine: [college, dormName ? '宿舍 ' + dormName : ''].filter(Boolean).join(' · ')
        })
      })
    }).catch(showError)
    api.stats().then((stats) => {
      const s = stats || {}
      this.setData({
        stats: {
          onSale: s.onSaleCount || 0,
          sold: s.soldCount || 0,
          pending: s.pendingOrderCount || 0,
          selling: s.sellingOrderCount || 0
        }
      })
    }).catch(showError)
  },
  go(e) { wx.navigateTo({ url: e.currentTarget.dataset.url }) },
  switchCourse() {
    wx.reLaunch({ url: '/pages/course/course' })
  },
  onAvatarErr() {
    if (this.data.user && this.data.user.avatarUrl) {
      this.setData({ 'user.avatarUrl': '' })
    }
  },
  bindWx() {
    wx.login({
      success: (res) => {
        if (!res.code) return wx.showToast({ title: '没有拿到微信登录凭证', icon: 'none' })
        api.wxBind({ code: res.code }).then(() => {
          wx.showToast({ title: '已绑定微信', icon: 'success' })
          this.onShow()
        }).catch(showError)
      },
      fail: () => wx.showToast({ title: '微信登录失败', icon: 'none' })
    })
  },
  logout() {
    api.logout().catch(() => {}).then(() => {
      socket.close()
      session.clear()
      wx.reLaunch({ url: '/pages/login/login' })
    })
  }
})
