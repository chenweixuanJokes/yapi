import React from 'react';
import {
  QuestionCircleOutlined,
  LockOutlined,
  UserOutlined,
  FolderOpenOutlined,
  EditOutlined,
  MenuOutlined,
  UnlockOutlined,
  PlusOutlined,
  ExclamationCircleOutlined,
  DownOutlined,
  TeamOutlined,
  StarOutlined,
  SearchOutlined,
  PlusCircleOutlined,
  MailOutlined,
  LogoutOutlined,
  InboxOutlined,
  FolderOutlined,
  FileOutlined,
  DeleteOutlined,
  DatabaseOutlined,
  CopyOutlined,
  CheckOutlined,
  AppstoreOutlined,
  ApiOutlined,
  CloseOutlined,
  CaretDownOutlined,
} from '@ant-design/icons';

/**
 * antd 3 Icon 兼容层。
 *
 * <p>antd 5 移除了 <Icon type="xxx" />，改为独立图标组件（<XxxOutlined />）。
 * 业务代码大量使用 <Icon type="question-circle-o" />，本组件按 type 映射到对应 antd 5 图标，
 * 避免逐处改写。新增图标只需在 MAP 加一项。
 *
 * <p>用法不变：<Icon type="edit" />
 */
const MAP = {
  'question-circle-o': QuestionCircleOutlined,
  'question-circle': QuestionCircleOutlined,
  lock: LockOutlined,
  user: UserOutlined,
  'folder-open': FolderOpenOutlined,
  edit: EditOutlined,
  bars: MenuOutlined,
  unlock: UnlockOutlined,
  plus: PlusOutlined,
  'exclamation-circle-o': ExclamationCircleOutlined,
  'exclamation-circle': ExclamationCircleOutlined,
  down: DownOutlined,
  'caret-down': CaretDownOutlined,
  team: TeamOutlined,
  star: StarOutlined,
  search: SearchOutlined,
  'plus-circle': PlusCircleOutlined,
  mail: MailOutlined,
  logout: LogoutOutlined,
  inbox: InboxOutlined,
  folder: FolderOutlined,
  file: FileOutlined,
  delete: DeleteOutlined,
  database: DatabaseOutlined,
  copy: CopyOutlined,
  check: CheckOutlined,
  close: CloseOutlined,
  'appstore-o': AppstoreOutlined,
  appstore: AppstoreOutlined,
  api: ApiOutlined,
};

export default function Icon({ type, ...rest }) {
  const Cmp = MAP[type];
  if (!Cmp) {
    if (typeof console !== 'undefined') {
      // eslint-disable-next-line no-console
      console.warn(`[Icon] 未映射的 type: ${type}，请在 components/Icon/index.js 补充`);
    }
    return null;
  }
  return React.createElement(Cmp, rest);
}
