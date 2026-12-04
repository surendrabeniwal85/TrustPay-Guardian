import { describe, it, expect, vi, beforeEach } from 'vitest';
import { configureStore } from '@reduxjs/toolkit';
import notificationReducer, { fetchUnreadCount, fetchNotifications } from '../store/slices/notificationSlice';
import { api } from '../api/axiosClient';

vi.mock('../api/axiosClient', () => ({
  api: {
    get: vi.fn(),
    patch: vi.fn(),
  },
}));

describe('notificationSlice', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('parses unreadCount object payload from /notifications/unread-count', async () => {
    vi.mocked(api.get).mockResolvedValueOnce({
      data: { success: true, data: { unreadCount: 4 } },
    } as never);

    const store = configureStore({ reducer: { notifications: notificationReducer } });
    await store.dispatch(fetchUnreadCount());

    expect(store.getState().notifications.unreadCount).toBe(4);
  });

  it('loads notification array from /notifications', async () => {
    vi.mocked(api.get).mockResolvedValueOnce({
      data: {
        success: true,
        data: [
          {
            id: 1,
            type: 'ACCOUNT_CREATED',
            title: 'Welcome',
            message: 'Account active',
            readAt: null,
            createdAt: '2026-11-28T00:00:00Z',
          },
        ],
      },
    } as never);

    const store = configureStore({ reducer: { notifications: notificationReducer } });
    await store.dispatch(fetchNotifications());

    expect(store.getState().notifications.notifications).toHaveLength(1);
    expect(store.getState().notifications.notifications[0].title).toBe('Welcome');
  });
});
