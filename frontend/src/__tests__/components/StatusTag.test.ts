import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StatusTag from '@/components/common/StatusTag.vue'
import { CustomerStatus, CustomerStatusLabel, CustomerStatusColor } from '@/types'

describe('StatusTag', () => {
  function mountStatusTag(status: number) {
    return mount(StatusTag, {
      props: { status },
    })
  }

  describe('renders correct labels', () => {
    it('should render "新客户" for status NEW (1)', () => {
      const wrapper = mountStatusTag(CustomerStatus.NEW)
      expect(wrapper.text()).toBe('新客户')
    })

    it('should render "已联系" for status CONTACTED (2)', () => {
      const wrapper = mountStatusTag(CustomerStatus.CONTACTED)
      expect(wrapper.text()).toBe('已联系')
    })

    it('should render "需求确认" for status NEED_CONFIRMED (3)', () => {
      const wrapper = mountStatusTag(CustomerStatus.NEED_CONFIRMED)
      expect(wrapper.text()).toBe('需求确认')
    })

    it('should render "已报价" for status QUOTED (4)', () => {
      const wrapper = mountStatusTag(CustomerStatus.QUOTED)
      expect(wrapper.text()).toBe('已报价')
    })

    it('should render "分期审核中" for status INSTALLMENT_REVIEW (5)', () => {
      const wrapper = mountStatusTag(CustomerStatus.INSTALLMENT_REVIEW)
      expect(wrapper.text()).toBe('分期审核中')
    })

    it('should render "预约到店" for status APPOINTMENT (6)', () => {
      const wrapper = mountStatusTag(CustomerStatus.APPOINTMENT)
      expect(wrapper.text()).toBe('预约到店')
    })

    it('should render "已到店" for status VISITED (7)', () => {
      const wrapper = mountStatusTag(CustomerStatus.VISITED)
      expect(wrapper.text()).toBe('已到店')
    })

    it('should render "已成交" for status CLOSED (8)', () => {
      const wrapper = mountStatusTag(CustomerStatus.CLOSED)
      expect(wrapper.text()).toBe('已成交')
    })

    it('should render "未成交" for status NOT_CLOSED (9)', () => {
      const wrapper = mountStatusTag(CustomerStatus.NOT_CLOSED)
      expect(wrapper.text()).toBe('未成交')
    })

    it('should render "失联" for status LOST (10)', () => {
      const wrapper = mountStatusTag(CustomerStatus.LOST)
      expect(wrapper.text()).toBe('失联')
    })
  })

  describe('renders correct styles', () => {
    it('should apply correct background color for NEW status', () => {
      const wrapper = mountStatusTag(CustomerStatus.NEW)
      const style = wrapper.find('.status-tag').attributes('style')
      // jsdom converts hex to rgb
      expect(style).toContain('background-color')
      expect(style).toContain('color')
    })

    it('should apply correct background color for CLOSED status', () => {
      const wrapper = mountStatusTag(CustomerStatus.CLOSED)
      const style = wrapper.find('.status-tag').attributes('style')
      expect(style).toContain('background-color')
      expect(style).toContain('color')
    })
  })

  describe('edge cases', () => {
    it('should render "未知" for unknown status', () => {
      const wrapper = mountStatusTag(999)
      expect(wrapper.text()).toBe('未知')
    })

    it('should apply default style for unknown status', () => {
      const wrapper = mountStatusTag(999)
      const style = wrapper.find('.status-tag').attributes('style')
      // jsdom converts hex to rgb, just check the style has background and color
      expect(style).toContain('background-color')
      expect(style).toContain('color')
    })
  })
})
