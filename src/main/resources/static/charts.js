// Thème global Chart.js (chargé juste après chart.umd.min.js)
(() => {
  if (typeof Chart === 'undefined') return;
  const sombre = matchMedia('(prefers-color-scheme: dark)').matches;
  const texte = sombre ? '#98a0c7' : '#667085';
  const grille = sombre ? 'rgba(255,255,255,.07)' : 'rgba(20,23,43,.06)';
  Chart.defaults.font.family = "'Plus Jakarta Sans', system-ui, sans-serif";
  Chart.defaults.font.weight = 500;
  Chart.defaults.color = texte;
  Chart.defaults.borderColor = grille;
  Chart.defaults.maintainAspectRatio = true;
  Chart.defaults.plugins.legend.labels.usePointStyle = true;
  Chart.defaults.plugins.legend.labels.boxWidth = 8;
  Chart.defaults.plugins.tooltip.backgroundColor = sombre ? '#252a4d' : '#14172b';
  Chart.defaults.plugins.tooltip.padding = 12;
  Chart.defaults.plugins.tooltip.cornerRadius = 12;
  Chart.defaults.elements.bar.borderRadius = 8;
  Chart.defaults.elements.bar.borderSkipped = false;
  Chart.defaults.elements.line.tension = 0.4;
  Chart.defaults.elements.line.borderWidth = 3;
  Chart.defaults.elements.point.radius = 4;
  Chart.defaults.elements.point.hoverRadius = 6;
  Chart.defaults.elements.arc.borderWidth = 0;
})();
