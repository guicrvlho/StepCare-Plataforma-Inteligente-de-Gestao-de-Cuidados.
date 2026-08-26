import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { SidebarComponent } from '../sidebar/sidebar.component';

@Component({
  selector: 'app-responsavel-shell',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent],
  templateUrl: './responsavel-shell.component.html',
  styleUrl: './responsavel-shell.component.scss',
})
export class ResponsavelShellComponent {}
