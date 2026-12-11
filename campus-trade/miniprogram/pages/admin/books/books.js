const api = require('../../../utils/api')
const adminSession = require('../../../utils/admin-session')
const { showError } = require('../../../utils/request')
const { unwrapList, labelOf, formatTime } = require('../../../utils/format')

const STATUS_LABEL = {
  QUEUED: '排队中',
  RUNNING: '识别中',
  DONE: '已完成',
  NEED_RETAKE: '需补拍',
  FAILED: '识别失败'
}

Page({
  data: {
    status: 'ALL',
    tabs: [
      { id: 'ALL', label: '全部' },
      { id: 'DONE', label: '已完成' },
      { id: 'NEED_RETAKE', label: '需补拍' },
      { id: 'FAILED', label: '识别失败' },
      { id: 'QUEUED', label: '排队中' },
      { id: 'RUNNING', label: '识别中' }
    ],
    list: []
  },
  onShow() {
    if (!adminSession.ensure()) return
    api.ensureMeta().catch(() => {}).then(() => this.load())
  },
  setStatus(e) {
    this.setData({ status: e.currentTarget.dataset.id })
    this.load()
  },
  load() {
    const query = { page: 1, size: 20 }
    if (this.data.status !== 'ALL') query.status = this.data.status
    api.adminBookAssessments(query).then((data) => {
      const list = unwrapList(data).list.map((item) => {
        const grade = item.grade ? labelOf('bookGrade', item.grade) : ''
        return {
          assessmentId: item.assessmentId,
          sellerId: item.sellerId,
          statusLabel: STATUS_LABEL[item.status] || item.status || '',
          kindLabel: labelOf('bookKind', item.bookKind) || '纸质书',
          gradeText: item.grade ? item.grade + (grade ? ' ' + grade : '') : '',
          inspectedText: formatTime(item.inspectedAt)
        }
      })
      this.setData({ list })
    }).catch(showError)
  },
  open(e) {
    wx.navigateTo({ url: '/pages/admin/book/book?id=' + e.currentTarget.dataset.id })
  }
})
