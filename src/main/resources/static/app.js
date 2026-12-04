// Met en surbrillance le lien actif du menu latéral
document.addEventListener('DOMContentLoaded', () => {
  const chemin = location.pathname.replace(/\/+$/, '') || '/';
  let meilleur = null, longueur = -1;
  document.querySelectorAll('nav a[href]').forEach(a => {
    const h = new URL(a.href, location.origin).pathname.replace(/\/+$/, '') || '/';
    const ok = h === '/' ? chemin === '/' : (chemin === h || chemin.startsWith(h + '/'));
    if (ok && h.length > longueur) { meilleur = a; longueur = h.length; }
  });
  if (meilleur) meilleur.classList.add('active');
});
