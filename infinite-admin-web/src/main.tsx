import React from 'react';
import ReactDOM from 'react-dom/client';
// animal-island-ui 样式必须在任何组件渲染前引入（仅引入一次）
import 'animal-island-ui/style';
import './styles/global.css';
import App from './App';

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);
