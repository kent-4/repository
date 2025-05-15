// Set current year in footer
       document.getElementById('currentYear').textContent = new Date().getFullYear();

       // Smooth scroll for anchor links in navbar
       document.querySelectorAll('#mainNavbar a[href^="/#"]').forEach(anchor => {
           anchor.addEventListener('click', function (e) {
               const href = this.getAttribute('href');
               if (href.startsWith("/#")) { // Only for on-page anchors
                   e.preventDefault();
                   const targetId = href.substring(2); // Remove '/#'
                   const targetElement = document.getElementById(targetId);
                   if (targetElement) {
                       // If navbar is sticky, account for its height
                       const navbarHeight = document.querySelector('.site-header.sticky-top')?.offsetHeight || 0;
                       const elementPosition = targetElement.getBoundingClientRect().top;
                       const offsetPosition = elementPosition + window.pageYOffset - navbarHeight;

                       window.scrollTo({
                           top: offsetPosition,
                           behavior: "smooth"
                       });
                       // Close mobile navbar if open
                       const navbarToggler = document.querySelector('#mainNavbar .navbar-toggler');
                       const mainNavbar = document.getElementById('mainNavbar');
                       if (navbarToggler && mainNavbar.classList.contains('show')) {
                           new bootstrap.Collapse(mainNavbar).hide();
                       }
                   }
               }
           });
       });