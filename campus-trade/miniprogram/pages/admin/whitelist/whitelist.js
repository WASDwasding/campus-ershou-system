const api = require('../../../utils/api')
const adminSession = require('../../../utils/admin-session')
const { showError } = require('../../../utils/request')
const { formatTime, unwrapList } = require('../../../utils/format')

function parseBatch(text) {
  const lines = String(text || '').split(/\r?\n/).map((s) => s.trim()).filter(Boolean)
  const entries = []
  for (let i = 0; i < lines.length; i += 1) {
    const parts = lines[i].split(/[,，\t]+/).map((s) => s.trim())
    const studentNo = parts[0] || ''
    if (!/^\d{6,20}$/.test(studentNo)) {
      throw new Error('第 ' + (i + 1) + ' 行学号格式错误（需 6–20 位数字）')
    }
    const statusRaw = (parts[3] || 'ACTIVE').toUpperCase()
    if (statusRaw !== 'ACTIVE' && statusRaw !== 'LEFT') {
      throw new Error('第 ' + (i + 1) + ' 行状态只能是 ACTIVE 或 LEFT')
    }
    const item = { studentNo, status: statusRaw }
    if (parts[1]) item.name = parts[1]
    if (parts[2]) item.college = parts[2]
    entries.push(item)
  }
  return entries
}

Page({
  data: {
    status: '',
    keyword: '',
    batchText: '',
    submitting: false,
    tabs: [
      { id: '', label: '全部' },
      { id: 'ACTIVE', label: '在校' },
      { id: 'LEFT', label: '已离校' }
    ],
    list: []
  },
  onShow() {
    if (!adminSession.ensure()) return
    this.load()
  },
  onKeyword(e) {
    this.setData({ keyword: e.detail.value })
  },
  onBatchInput(e) {
    this.setData({ batchText: e.detail.value })
  },
  setStatus(e) {
    this.setData({ status: e.currentTarget.dataset.id }, () => this.load())
  },
  load() {
    const query = { page: 1, size: 50 }
    if (this.data.status) query.status = this.data.status
    if ((this.data.keyword || '').trim()) query.keyword = this.data.keyword.trim()
    api.adminWhitelist(query).then((res) => {
      const list = unwrapList(res).map((item) =>
        Object.assign({}, item, {
          updatedText: item.updatedAt ? formatTime(item.updatedAt) : ''
        })
      )
      this.setData({ list })
    }).catch(showError)
  },
  importBatch() {
    if (this.data.submitting) return
    let entries
    try {
      entries = parseBatch(this.data.batchText)
    } catch (e) {
      wx.showToast({ title: e.message || '格式有误', icon: 'none' })
      return
    }
    if (!entries.length) {
      wx.showToast({ title: '请输入至少一条学号记录', icon: 'none' })
      return
    }
    if (entries.length > 100) {
      wx.showToast({ title: '单次最多导入 100 条', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    api.importWhitelist(entries).then((res) => {
      const msg = '已导入：新增 ' + (res.inserted || 0) + '，更新 ' + (res.updated || 0)
      wx.showToast({ title: msg, icon: 'none' })
      this.setData({ batchText: '' })
      this.load()
    }).catch(showError).finally(() => {
      this.setData({ submitting: false })
    })
  }
})
